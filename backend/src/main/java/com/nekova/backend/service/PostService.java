package com.nekova.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nekova.backend.dto.PostCreateDTO;
import com.nekova.backend.dto.PostDetailVO;
import com.nekova.backend.dto.PostVO;
import com.nekova.backend.entity.Post;
import com.nekova.backend.entity.PostCollection;
import com.nekova.backend.entity.PostLike;
import com.nekova.backend.entity.User;
import com.nekova.backend.repository.PostCollectionRepository;
import com.nekova.backend.repository.PostLikeRepository;
import com.nekova.backend.repository.PostRepository;
import com.nekova.backend.repository.UserFollowRepository;
import com.nekova.backend.repository.UserRepository;
import com.nekova.backend.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostService {

    private static final int MAX_POST_IMAGES = 3;

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostCollectionRepository postCollectionRepository;
    private final UserFollowRepository userFollowRepository;
    private final CommentRepository commentRepository;
    private final UserMediaService userMediaService;
    // 注入推荐服务
    private final RecommendationService recommendationService;
    private final ObjectMapper objectMapper;

    public List<PostVO> getFilteredPosts(String tab, String sort, String q, Long userId) {
        List<Post> allPosts;

        // 1. 【核心逻辑：根据频道（Tab）确定基础数据池】
        if ("follow".equals(tab) && userId != null) {
            // A. 关注频道：直接从数据库查关注人的帖子
            List<Long> followingIds = userFollowRepository.findByFollowerIdOrderByCreatedAtDesc(userId).stream()
                    .map(follow -> follow.getFollowing().getId())
                    .collect(Collectors.toList());

            if (followingIds.isEmpty()) {
                allPosts = new ArrayList<>();
            } else {
                allPosts = postRepository.findAllByAuthorIdIn(followingIds);
            }
        } else if ("recommend".equals(tab) && userId != null) {
            // B. 推荐频道：调用协同过滤算法
            List<Long> recommendedIds = recommendationService.getRecommendedPostIds(userId);

            if (recommendedIds.isEmpty()) {
                // 如果没有交互数据（冷启动），兜底返回全表
                allPosts = postRepository.findAll();
            } else {
                // 根据算法推荐的 ID 列表获取帖子
                List<Post> fetchedPosts = postRepository.findAllByIdIn(recommendedIds);

                // 关键点：数据库返回的顺序是不确定的，需要根据 recommendedIds 的顺序进行精排
                Map<Long, Post> postMap = fetchedPosts.stream()
                        .collect(Collectors.toMap(Post::getId, p -> p));

                allPosts = recommendedIds.stream()
                        .map(postMap::get)
                        .filter(Objects::nonNull) // 过滤掉推荐列表里但在数据库中已被删除的帖子
                        .collect(Collectors.toList());

                // 补齐逻辑：如果推荐的数据太少，可以并入其他帖子（可选）
                if (allPosts.size() < 10) {
                    List<Post> extraPosts = postRepository.findAll();
                    for (Post p : extraPosts) {
                        if (!allPosts.contains(p))
                            allPosts.add(p);
                        if (allPosts.size() >= 50)
                            break;
                    }
                }
            }
        } else {
            // C. 默认频道（未登录推荐或全站展示）
            allPosts = postRepository.findAll();
        }

        // 2. 【关键词搜索】基于基础池进行过滤
        if (q != null && !q.trim().isEmpty()) {
            String keyword = q.toLowerCase();
            allPosts = allPosts.stream()
                    .filter(post -> post.getTitle().toLowerCase().contains(keyword)
                            || post.getContent().toLowerCase().contains(keyword))
                    .collect(Collectors.toList());
        }

        // 3. 【排序逻辑】
        // 注意：如果是“recommend”且没有手动点击“按点赞数”等排序，则保留算法排好的顺序
        if ("likes".equals(sort)) {
            allPosts.sort((p1, p2) -> p2.getLikeCount().compareTo(p1.getLikeCount()));
        } else if ("bookmarks".equals(sort)) {
            allPosts.sort((p1, p2) -> Integer.compare(
                    p2.getLikeCount() + p2.getCommentCount(),
                    p1.getLikeCount() + p1.getCommentCount()));
        } else if ("latest".equals(sort) || (!"recommend".equals(tab))) {
            // 只有显式要求最新，或者在非推荐 Tab 下，才强制按时间排
            allPosts.sort((p1, p2) -> p2.getCreatedAt().compareTo(p1.getCreatedAt()));
        }

        // 4. 转换为 VO 传给前端
        return allPosts.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    /**
     * 发布新帖子
     */
    @Transactional
    public void createPost(PostCreateDTO dto) {
        User author = userRepository.findById(dto.getAuthorId())
                .orElseThrow(() -> new RuntimeException("发帖失败：用户不存在"));
        List<String> imageUrls = normalizeImageUrls(dto.getImageUrls());

        Post post = Post.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .imageUrlsJson(toImageUrlsJson(imageUrls))
                .author(author)
                .viewCount(0)
                .likeCount(0)
                .commentCount(0)
                .build();

        postRepository.save(post);
    }

    /**
     * 获取单篇帖子详情
     */
    public PostDetailVO getPostDetail(Long id, Long currentUserId) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("获取失败：帖子不存在"));

        boolean isLiked = false;
        boolean isCollected = false;
        boolean isFollowed = false;

        if (currentUserId != null) {
            isLiked = postLikeRepository.findByUserIdAndPostId(currentUserId, id).isPresent();
            isCollected = postCollectionRepository.findByUserIdAndPostId(currentUserId, id).isPresent();
            isFollowed = userFollowRepository.findByFollowerIdAndFollowingId(currentUserId, post.getAuthor().getId())
                    .isPresent();
        }

        return PostDetailVO.builder()
                .id(post.getId())
                .title(post.getTitle())
                .content(post.getContent())
                .authorId(post.getAuthor().getId())
                .authorName(post.getAuthor().getNickname())
                .avatarUrl(post.getAuthor().getAvatarUrl())
                .authorIpLocation(post.getAuthor().getIpLocation())
                .authorRole(post.getAuthor().getRole().name())
                .likeCount(post.getLikeCount())
                .commentCount(post.getCommentCount())
                .imageUrls(parseImageUrls(post.getImageUrlsJson()))
                .createdAt(post.getCreatedAt())
                .isLiked(isLiked)
                .isCollected(isCollected)
                .isFollowed(isFollowed)
                .build();
    }

    /**
     * 切换点赞状态
     */
    @Transactional
    public boolean toggleLike(Long postId, Long userId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new RuntimeException("帖子不存在"));
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("用户不存在"));

        Optional<PostLike> existingLike = postLikeRepository.findByUserIdAndPostId(userId, postId);

        if (existingLike.isPresent()) {
            postLikeRepository.delete(existingLike.get());
            post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
            postRepository.save(post);
            return false;
        } else {
            PostLike newLike = PostLike.builder().user(user).post(post).build();
            postLikeRepository.save(newLike);
            post.setLikeCount(post.getLikeCount() + 1);
            postRepository.save(post);
            return true;
        }
    }

    /**
     * 切换收藏状态
     */
    @Transactional
    public boolean toggleCollection(Long postId, Long userId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new RuntimeException("帖子不存在"));
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("用户不存在"));

        Optional<PostCollection> existingCollection = postCollectionRepository.findByUserIdAndPostId(userId, postId);

        if (existingCollection.isPresent()) {
            postCollectionRepository.delete(existingCollection.get());
            return false;
        } else {
            PostCollection newCollection = PostCollection.builder().user(user).post(post).build();
            postCollectionRepository.save(newCollection);
            return true;
        }
    }

    @Transactional
    public void deletePost(Long postId, Long userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("帖子不存在"));

        if (userId == null || !Objects.equals(post.getAuthor().getId(), userId)) {
            throw new RuntimeException("仅作者可删除帖子");
        }

        List<String> imageUrls = parseImageUrls(post.getImageUrlsJson());
        Long authorId = post.getAuthor().getId();

        postLikeRepository.deleteByPostId(postId);
        postCollectionRepository.deleteByPostId(postId);
        commentRepository.deleteByPostId(postId);
        postRepository.delete(post);
        userMediaService.deletePostImages(authorId, imageUrls);
    }

    /**
     * 内部通用方法：VO转换
     */
    private PostVO convertToVO(Post post) {
        String content = post.getContent();
        String snippet = (content != null && content.length() > 100) ? content.substring(0, 100) + "..." : content;

        return PostVO.builder()
                .id(post.getId())
                .title(post.getTitle())
                .snippet(snippet)
                .authorId(post.getAuthor() != null ? post.getAuthor().getId() : null)
                .authorName(post.getAuthor() != null ? post.getAuthor().getNickname() : "未知作者")
                .avatarUrl(post.getAuthor() != null ? post.getAuthor().getAvatarUrl() : null)
                .authorRole(post.getAuthor() != null ? post.getAuthor().getRole().name() : "LEARNER")
                .likeCount(post.getLikeCount())
                .commentCount(post.getCommentCount())
                .imageUrls(parseImageUrls(post.getImageUrlsJson()))
                .createdAt(post.getCreatedAt())
                .build();
    }

    private List<String> normalizeImageUrls(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return Collections.emptyList();
        }
        return imageUrls.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .limit(MAX_POST_IMAGES)
                .collect(Collectors.toList());
    }

    private String toImageUrlsJson(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(imageUrls);
        } catch (Exception e) {
            throw new RuntimeException("帖子图片数据保存失败", e);
        }
    }

    private List<String> parseImageUrls(String imageUrlsJson) {
        if (imageUrlsJson == null || imageUrlsJson.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            JsonNode node = objectMapper.readTree(imageUrlsJson);
            if (node.isArray()) {
                List<String> parsed = objectMapper.readValue(imageUrlsJson, new TypeReference<List<String>>() {
                });
                return normalizeImageUrls(parsed);
            }
            if (node.isTextual()) {
                return normalizeImageUrls(Collections.singletonList(node.asText()));
            }
        } catch (Exception e) {
            return normalizeImageUrls(Collections.singletonList(imageUrlsJson));
        }
        return Collections.emptyList();
    }
}