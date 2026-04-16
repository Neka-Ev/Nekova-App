package com.nekova.backend.service;

import com.nekova.backend.dto.PostVO;
import com.nekova.backend.dto.UserRoleUpdateRequest;
import com.nekova.backend.dto.UserCardVO;
import com.nekova.backend.dto.UserProfileVO;
import com.nekova.backend.dto.UserProfileUpdateRequest;
import com.nekova.backend.entity.Post;
import com.nekova.backend.entity.User;
import com.nekova.backend.entity.UserFollow;
import com.nekova.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.FORBIDDEN;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostCollectionRepository postCollectionRepository;
    private final UserFollowRepository userFollowRepository;
    private final IpLocationService ipLocationService;

    /**
     * 获取用户的个人资料 (包含真实的粉丝数和关注数统计)
     */
    public UserProfileVO getUserProfile(Long userId, String clientIp, Long actorUserId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        String ipLocation = user.getIpLocation();
        if (actorUserId != null && Objects.equals(actorUserId, userId)) {
            ipLocation = ipLocationService.refreshIpLocation(user, clientIp);
        }

        // 使用 JPA 的 countBy 方法直接从数据库精准统计
        long followingCount = userFollowRepository.countByFollowerId(userId); // 我关注了多少人
        long followerCount = userFollowRepository.countByFollowingId(userId); // 有多少人关注我

        return UserProfileVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .coverUrl(user.getCoverUrl())
                .bio(user.getBio())
                .location(user.getLocation())
                .industry(user.getIndustry())
                .education(user.getEducation())
                .ipAddress(user.getIpAddress())
                .ipLocation(ipLocation)
                .followingCount(followingCount)
                .followerCount(followerCount)
                .build();
    }

    @Transactional
    public UserProfileVO updateUserProfile(Long userId, UserProfileUpdateRequest request, String clientIp, Long actorUserId) {
        if (actorUserId == null || !Objects.equals(actorUserId, userId)) {
            throw new ResponseStatusException(FORBIDDEN, "仅支持本人编辑个人资料");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (request.getNickname() != null && !request.getNickname().trim().isEmpty()) {
            user.setNickname(request.getNickname().trim());
        }

        user.setAvatarUrl(normalizeText(request.getAvatarUrl()));
        user.setCoverUrl(normalizeText(request.getCoverUrl()));
        user.setBio(normalizeText(request.getBio()));
        user.setLocation(normalizeText(request.getLocation()));
        user.setIndustry(normalizeText(request.getIndustry()));
        user.setEducation(normalizeText(request.getEducation()));

        if (clientIp != null && !clientIp.isBlank()) {
            user.setIpAddress(clientIp);
        }

        userRepository.save(user);
        return getUserProfile(userId, clientIp, actorUserId);
    }

    @Transactional
    public UserProfileVO updateIpLocationFromClientProbe(Long userId, Long actorUserId, String clientProbeLabel) {
        if (actorUserId == null || !Objects.equals(actorUserId, userId)) {
            throw new ResponseStatusException(FORBIDDEN, "仅支持本人更新IP属地");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        String normalized = ipLocationService.normalizeClientLocationLabel(clientProbeLabel);
        if (normalized != null && !Objects.equals(normalized, user.getIpLocation())) {
            user.setIpLocation(normalized);
            userRepository.save(user);
        }

        return getUserProfile(userId, null, actorUserId);
    }

    @Transactional
    public User updateUserRole(Long userId, Long actorUserId, UserRoleUpdateRequest request) {
        if (actorUserId == null || !Objects.equals(actorUserId, userId)) {
            throw new ResponseStatusException(FORBIDDEN, "仅支持本人修改身份");
        }
        if (request == null || request.getRole() == null) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "role 不能为空");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        user.setRole(request.getRole());
        return userRepository.save(user);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 获取用户发布的帖子 (我的发布)
     */
    public List<PostVO> getUserPublishedPosts(Long userId) {
        // 过滤出该作者的帖子，并按时间倒序排列 (最新的在最前)
        return postRepository.findAll().stream()
                .filter(p -> p.getAuthor().getId().equals(userId))
                .sorted((p1, p2) -> p2.getCreatedAt().compareTo(p1.getCreatedAt()))
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取用户点赞过的帖子 (我的赞同)
     */
    public List<PostVO> getUserLikedPosts(Long userId) {
        return postLikeRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(like -> convertToVO(like.getPost())) // 从点赞记录中提取出原帖子实体
                .collect(Collectors.toList());
    }

    /**
     * 获取用户收藏过的帖子 (我的收藏)
     */
    public List<PostVO> getUserCollectedPosts(Long userId) {
        return postCollectionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(collection -> convertToVO(collection.getPost())) // 从收藏记录中提取出原帖子实体
                .collect(Collectors.toList());
    }

    /**
     * 关注 / 取消关注 核心逻辑
     * 
     * @return true表示关注成功，false表示取消关注成功
     */
    @Transactional
    public boolean toggleFollow(Long followerId, Long followingId) {
        // 防呆设计：后端也必须拦截自己关注自己的非法操作
        if (followerId.equals(followingId)) {
            throw new RuntimeException("操作失败：不能关注自己");
        }

        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new RuntimeException("关注者不存在"));
        User following = userRepository.findById(followingId)
                .orElseThrow(() -> new RuntimeException("被关注的作者不存在"));

        // 去 user_follows 表查询是否已经存在关注关系
        Optional<UserFollow> existFollow = userFollowRepository.findByFollowerIdAndFollowingId(followerId, followingId);

        if (existFollow.isPresent()) {
            // 1. 如果记录存在，说明之前关注过，本次操作为【取消关注】
            userFollowRepository.delete(existFollow.get());
            return false;
        } else {
            // 2. 如果记录不存在，本次操作为【新增关注】
            UserFollow newFollow = UserFollow.builder()
                    .follower(follower)
                    .following(following)
                    .build();
            userFollowRepository.save(newFollow);
            return true;
        }
    }

    /**
     * 内部通用方法：将 Post 实体类转换为传给前端的 PostVO (视图对象)
     * 主要用于截取长文本生成摘要，防止列表接口返回数据过大
     */
    private PostVO convertToVO(Post post) {
        String content = post.getContent();
        // 如果正文超过100字，截取前100字并在末尾加上省略号
        String snippet = content.length() > 100 ? content.substring(0, 100) + "..." : content;

        return PostVO.builder()
                .id(post.getId())
                .title(post.getTitle())
                .snippet(snippet)
                .authorId(post.getAuthor().getId())
                .authorName(post.getAuthor().getNickname())
                .avatarUrl(post.getAuthor().getAvatarUrl())
                .authorRole(post.getAuthor().getRole().name())
                .likeCount(post.getLikeCount())
                .commentCount(post.getCommentCount())
                .createdAt(post.getCreatedAt())
                .build();
    }
      public List<UserCardVO> getFollowingList(Long currentUserId) {
        return userFollowRepository.findByFollowerIdOrderByCreatedAtDesc(currentUserId).stream().map(follow -> {
            User targetUser = follow.getFollowing();
            // 判断对方有没有关注我？
            boolean isMutual = userFollowRepository.findByFollowerIdAndFollowingId(targetUser.getId(), currentUserId).isPresent();
            return UserCardVO.builder()
                    .userId(targetUser.getId())
                    .nickname(targetUser.getNickname())
                    .role(targetUser.getRole().name())
                    .avatarUrl(targetUser.getAvatarUrl())
                    .isMutual(isMutual)
                    .build();
        }).collect(Collectors.toList());
    }

    /**
     * 获取关注我的人列表 (关注者/粉丝)
     */
    public List<UserCardVO> getFollowerList(Long currentUserId) {
        return userFollowRepository.findByFollowingIdOrderByCreatedAtDesc(currentUserId).stream().map(follow -> {
            User targetUser = follow.getFollower();
            // 判断我有没有关注对方？
            boolean isMutual = userFollowRepository.findByFollowerIdAndFollowingId(currentUserId, targetUser.getId()).isPresent();
            return UserCardVO.builder()
                    .userId(targetUser.getId())
                    .nickname(targetUser.getNickname())
                    .role(targetUser.getRole().name())
                    .avatarUrl(targetUser.getAvatarUrl())
                    .isMutual(isMutual)
                    .build();
        }).collect(Collectors.toList());
    }
}