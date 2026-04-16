package com.nekova.backend.web;

import com.nekova.backend.dto.PostVO;
import com.nekova.backend.dto.UserCardVO;
import com.nekova.backend.dto.IpLocationUpdateRequest;
import com.nekova.backend.dto.UserRoleUpdateRequest;
import com.nekova.backend.dto.UserProfileVO;
import com.nekova.backend.dto.UserProfileUpdateRequest;
import com.nekova.backend.dto.UserResponse;
import com.nekova.backend.entity.User;
import com.nekova.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.nekova.backend.dto.FollowActionDTO;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // 获取用户信息
    @GetMapping("/{id}/profile")
    public ResponseEntity<UserProfileVO> getProfile(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(userService.getUserProfile(id, resolveClientIp(request), actorUserId));
    }

    @PutMapping("/{id}/profile")
    public ResponseEntity<UserProfileVO> updateProfile(
            @PathVariable Long id,
            @RequestBody UserProfileUpdateRequest payload,
            @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(userService.updateUserProfile(id, payload, resolveClientIp(request), actorUserId));
    }

    @PutMapping("/{id}/ip-location")
    public ResponseEntity<UserProfileVO> updateIpLocation(
            @PathVariable Long id,
            @RequestBody IpLocationUpdateRequest payload,
            @RequestHeader(value = "X-User-Id", required = false) Long actorUserId
    ) {
        return ResponseEntity.ok(userService.updateIpLocationFromClientProbe(id, actorUserId, payload.getIpLocation()));
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<UserResponse> updateRole(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
            @RequestBody UserRoleUpdateRequest payload
    ) {
        User user = userService.updateUserRole(id, actorUserId, payload);
        return ResponseEntity.ok(UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .avatarUrl(user.getAvatarUrl())
                .githubProfileUrl(user.getGithubProfileUrl())
                .role(user.getRole())
                .token("dummy-token-" + user.getId())
                .build());
    }

    // 获取发布的帖子
    @GetMapping("/{id}/posts")
    public ResponseEntity<List<PostVO>> getPublishedPosts(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserPublishedPosts(id));
    }

    // 获取点赞的帖子
    @GetMapping("/{id}/likes")
    public ResponseEntity<List<PostVO>> getLikedPosts(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserLikedPosts(id));
    }

    // 获取收藏的帖子
    @GetMapping("/{id}/collections")
    public ResponseEntity<List<PostVO>> getCollectedPosts(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserCollectedPosts(id));
    }
    
    @PostMapping("/follow")
    public ResponseEntity<Boolean> toggleFollow(@RequestBody FollowActionDTO dto) {
        boolean currentState = userService.toggleFollow(dto.getFollowerId(), dto.getFollowingId());
        return ResponseEntity.ok(currentState);
    }
    @GetMapping("/{id}/following")
    public ResponseEntity<List<UserCardVO>> getFollowing(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getFollowingList(id));
    }

    @GetMapping("/{id}/followers")
    public ResponseEntity<List<UserCardVO>> getFollowers(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getFollowerList(id));
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}