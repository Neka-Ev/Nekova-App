package com.nekova.backend.web;

import com.nekova.backend.dto.LoginRequest;
import com.nekova.backend.dto.RegisterRequest;
import com.nekova.backend.dto.ForgotPasswordResetRequest;
import com.nekova.backend.dto.ChangePasswordRequest;
import com.nekova.backend.dto.GitHubLoginResult;
import com.nekova.backend.dto.UserResponse;
import com.nekova.backend.entity.Role;
import com.nekova.backend.entity.User;
import com.nekova.backend.service.AuthService;
import com.nekova.backend.service.EmailService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "认证接口", description = "处理登录、注册、验证码发送")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailService emailService;

    @PostMapping("/send-code")
    public ResponseEntity<String> sendVerificationCode(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        if (email == null || email.isEmpty()) {
            return ResponseEntity.badRequest().body("Email is required");
        }
        emailService.sendVerificationCode(email);
        return ResponseEntity.ok("Verification code sent");
    }

    @PostMapping("/forgot-password/send-code")
    public ResponseEntity<String> sendForgotPasswordCode(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body("Email is required");
        }
        authService.sendResetPasswordCode(email.trim());
        return ResponseEntity.ok("Reset verification code sent");
    }

    @PostMapping("/forgot-password/reset")
    public ResponseEntity<String> forgotPasswordReset(@RequestBody ForgotPasswordResetRequest request) {
        if (request.getEmail() == null || request.getCode() == null || request.getNewPassword() == null) {
            return ResponseEntity.badRequest().body("email, code and newPassword are required");
        }
        if (request.getConfirmPassword() != null && !request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body("两次输入的新密码不一致");
        }
        authService.resetPasswordByCode(request.getEmail().trim(), request.getCode().trim(), request.getNewPassword());
        return ResponseEntity.ok("密码重置成功");
    }

    @PostMapping("/change-password")
    public ResponseEntity<String> changePassword(
            @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
            @RequestBody ChangePasswordRequest request
    ) {
        if (request.getNewPassword() == null || request.getConfirmPassword() == null) {
            return ResponseEntity.badRequest().body("newPassword and confirmPassword are required");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body("两次输入的新密码不一致");
        }
        authService.changePassword(actorUserId, request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok("密码修改成功");
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest request) {
        User user = authService.register(request);
        return ResponseEntity.ok(mapToResponse(user));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@RequestBody LoginRequest request) {
        User user = authService.login(request);
        return ResponseEntity.ok(mapToResponse(user));
    }

    @PostMapping("/login/github")
    public ResponseEntity<UserResponse> githubLogin(@RequestBody Map<String, String> payload) {
        String code = payload.get("code");
        String roleStr = payload.get("role");

        Role role = Role.LEARNER; // Default role
        if (roleStr != null && !roleStr.isEmpty()) {
            try {
                role = Role.valueOf(roleStr);
            } catch (IllegalArgumentException e) {
                // Invalid role, keep default
            }
        }

        if (code == null) {
            return ResponseEntity.badRequest().build();
        }
        GitHubLoginResult result = authService.githubLogin(code, role);
        return ResponseEntity.ok(mapToResponse(result.getUser(), result.isFirstLogin()));
    }

    private UserResponse mapToResponse(User user) {
        return mapToResponse(user, false);
    }

    private UserResponse mapToResponse(User user, boolean githubRoleSelectionRequired) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .avatarUrl(user.getAvatarUrl())
                .githubProfileUrl(user.getGithubProfileUrl())
                .role(user.getRole())
                .githubRoleSelectionRequired(githubRoleSelectionRequired)
                .token("dummy-token-" + user.getId()) // Replace with JWT logic
                .build();
    }
}
