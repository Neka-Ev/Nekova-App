package com.nekova.backend.service;

import com.nekova.backend.developer.service.DeveloperDbInitializeService;
import com.nekova.backend.dto.GitHubLoginResult;
import com.nekova.backend.dto.LoginRequest;
import com.nekova.backend.dto.RegisterRequest;
import com.nekova.backend.entity.Role;
import com.nekova.backend.entity.User;
import com.nekova.backend.entity.VerificationScene;
import com.nekova.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String[] DEFAULT_AVATAR_URLS = {
            "/default-images/avatars/avatar-1.svg",
            "/default-images/avatars/avatar-2.svg",
            "/default-images/avatars/avatar-3.svg"
    };

    private static final String[] DEFAULT_COVER_URLS = {
            "/default-images/covers/cover-1.svg",
            "/default-images/covers/cover-2.svg",
            "/default-images/covers/cover-3.svg"
    };

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final DeveloperDbInitializeService developerDbInitializeService;

    @Value("${github.client-id:}")
    private String githubClientId;

    @Value("${github.client-secret:}")
    private String githubClientSecret;

    public User register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already in use");
        }

        // Verify code
        boolean verified = emailService.consumeVerificationCode(request.getEmail(), request.getCode(), VerificationScene.REGISTER);
        if (!verified) {
            throw new RuntimeException("Invalid or expired verification code");
        }

        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .nickname(request.getNickname())
                .avatarUrl(pickDefaultAvatarUrl())
                .coverUrl(pickDefaultCoverUrl())
                .role(request.getRole() != null ? request.getRole() : Role.LEARNER)
                .build();

        User saved = userRepository.save(user);
        if (saved.getRole() == Role.DEVELOPER) {
            developerDbInitializeService.developer_db_initialize(saved.getId());
        }
        return saved;
    }

    public User login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Invalid credentials");
        }

        ensureAvatarUrl(user);
        ensureCoverUrl(user);

        return user;
    }

    public GitHubLoginResult githubLogin(String code, Role role) {
        if (githubClientId == null || githubClientId.isBlank() || githubClientSecret == null || githubClientSecret.isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "GitHub OAuth 未配置，请先设置 github.client-id 与 github.client-secret");
        }
        // 1. Exchange code for access token
        String accessToken = getGithubAccessToken(code);

        // 2. Get user info
        Map<String, Object> userInfo = getGithubUserInfo(accessToken);
        String githubId = String.valueOf(userInfo.get("id"));
        String email = firstNonBlank((String) userInfo.get("email"), getGithubPrimaryEmail(accessToken));
        String avatarUrl = (String) userInfo.get("avatar_url");
        String login = (String) userInfo.get("login"); // username
        String nickname = firstNonBlank((String) userInfo.get("name"), login, "GitHub用户");
        String githubProfileUrl = firstNonBlank((String) userInfo.get("html_url"), login != null ? "https://github.com/" + login : null);

        // 3. Find or create user
        Optional<User> existingUser = userRepository.findByGithubId(githubId);
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            syncGithubProfile(user, nickname, avatarUrl, githubProfileUrl);
            if ((user.getEmail() == null || user.getEmail().isBlank()) && email != null && !email.isBlank()) {
                user.setEmail(email);
            }
            ensureCoverUrl(user);
            userRepository.save(user);
            if (user.getRole() == Role.DEVELOPER) {
                developerDbInitializeService.developer_db_initialize(user.getId());
            }
            return GitHubLoginResult.builder()
                    .user(user)
                    .firstLogin(false)
                    .build();
        }

        // Check if email already exists, if so, maybe link account? For now, we assume simple logic
        if (email != null && userRepository.existsByEmail(email)) {
             // Logic to link accounts could be here. For now, create new user or return error
             // Simplest: just update the existing user with githubId
             User user = userRepository.findByEmail(email)
                     .orElseThrow(() -> new RuntimeException("User not found"));
             if (user.getGithubId() != null && !user.getGithubId().equals(githubId)) {
                 throw new ResponseStatusException(BAD_REQUEST, "该邮箱已绑定其他 GitHub 账号");
             }
             user.setGithubId(githubId);
             syncGithubProfile(user, nickname, avatarUrl, githubProfileUrl);
             ensureCoverUrl(user);
             User saved = userRepository.save(user);
             if (saved.getRole() == Role.DEVELOPER) {
                 developerDbInitializeService.developer_db_initialize(saved.getId());
             }
             return GitHubLoginResult.builder()
                     .user(saved)
                     .firstLogin(false)
                     .build();
        }

        User newUser = User.builder()
                .githubId(githubId)
                .email(email) // Note: email might be null if user keeps it private
                .nickname(nickname)
                .avatarUrl(firstNonBlank(avatarUrl, pickDefaultAvatarUrl()))
                .githubProfileUrl(githubProfileUrl)
                .coverUrl(pickDefaultCoverUrl())
                .role(role != null ? role : Role.LEARNER)
                .build();

        User saved = userRepository.save(newUser);
        if (saved.getRole() == Role.DEVELOPER) {
            developerDbInitializeService.developer_db_initialize(saved.getId());
        }
        return GitHubLoginResult.builder()
                .user(saved)
                .firstLogin(true)
                .build();
    }

    public void sendResetPasswordCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "邮箱未注册"));
        if (user.getGithubId() != null && (user.getPasswordHash() == null || user.getPasswordHash().isBlank())) {
            throw new ResponseStatusException(BAD_REQUEST, "该账号仅支持 GitHub 登录，请使用 GitHub 登录后在个人中心设置密码");
        }
        emailService.sendVerificationCode(email, VerificationScene.RESET_PASSWORD);
    }

    public void resetPasswordByCode(String email, String code, String newPassword) {
        if (email == null || email.trim().isEmpty() || code == null || code.trim().isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "邮箱和验证码不能为空");
        }
        if (newPassword == null || newPassword.trim().length() < 6) {
            throw new ResponseStatusException(BAD_REQUEST, "新密码至少 6 位");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "邮箱未注册"));
        boolean verified = emailService.consumeVerificationCode(email, code, VerificationScene.RESET_PASSWORD);
        if (!verified) {
            throw new ResponseStatusException(BAD_REQUEST, "验证码错误或已过期");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(user);
    }

    public void changePassword(Long actorUserId, String currentPassword, String newPassword) {
        if (actorUserId == null) {
            throw new ResponseStatusException(FORBIDDEN, "未登录");
        }
        if (newPassword == null || newPassword.trim().length() < 6) {
            throw new ResponseStatusException(BAD_REQUEST, "新密码至少 6 位");
        }
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "请输入当前密码");
        }
        User user = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "用户不存在"));
        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "当前账号未设置密码，请先通过找回密码完成设置");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(BAD_REQUEST, "当前密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(user);
    }

    private String getGithubAccessToken(String code) {
        RestTemplate restTemplate = new RestTemplate();
        String url = "https://github.com/login/oauth/access_token";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Accept", "application/json");

        Map<String, String> body = Map.of(
                "client_id", githubClientId,
                "client_secret", githubClientSecret,
                "code", code
        );

        HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

        if (response.getBody() == null || response.getBody().get("access_token") == null) {
            throw new RuntimeException("Failed to get GitHub access token");
        }

        return (String) response.getBody().get("access_token");
    }

    private void ensureAvatarUrl(User user) {
        ensureAvatarUrl(user, null);
    }

    private void ensureAvatarUrl(User user, String preferredAvatarUrl) {
        if (user == null) return;
        String resolved = firstNonBlank(user.getAvatarUrl(), preferredAvatarUrl, pickDefaultAvatarUrl());
        if (!resolved.equals(user.getAvatarUrl())) {
            user.setAvatarUrl(resolved);
            userRepository.save(user);
        }
    }

    private String pickDefaultAvatarUrl() {
        int index = ThreadLocalRandom.current().nextInt(DEFAULT_AVATAR_URLS.length);
        return DEFAULT_AVATAR_URLS[index];
    }

    private void ensureCoverUrl(User user) {
        if (user == null) return;
        String resolved = firstNonBlank(user.getCoverUrl(), pickDefaultCoverUrl());
        if (!resolved.equals(user.getCoverUrl())) {
            user.setCoverUrl(resolved);
            userRepository.save(user);
        }
    }

    private String pickDefaultCoverUrl() {
        int index = ThreadLocalRandom.current().nextInt(DEFAULT_COVER_URLS.length);
        return DEFAULT_COVER_URLS[index];
    }

    private String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private Map<String, Object> getGithubUserInfo(String accessToken) {
        RestTemplate restTemplate = new RestTemplate();
        String url = "https://api.github.com/user";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, request, Map.class);

        return response.getBody();
    }

    private String getGithubPrimaryEmail(String accessToken) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "https://api.github.com/user/emails";

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);

            HttpEntity<Void> request = new HttpEntity<>(headers);
            ResponseEntity<Object[]> response = restTemplate.exchange(url, HttpMethod.GET, request, Object[].class);
            Object[] emails = response.getBody();
            if (emails == null) {
                return null;
            }
            for (Object item : emails) {
                if (!(item instanceof Map<?, ?> map)) {
                    continue;
                }
                Object primary = map.get("primary");
                Object verified = map.get("verified");
                Object email = map.get("email");
                if (Boolean.TRUE.equals(primary) && Boolean.TRUE.equals(verified) && email instanceof String value && !value.isBlank()) {
                    return value;
                }
            }
            for (Object item : emails) {
                if (item instanceof Map<?, ?> map) {
                    Object email = map.get("email");
                    if (email instanceof String value && !value.isBlank()) {
                        return value;
                    }
                }
            }
            return null;
        } catch (Exception ex) {
            return null;
        }
    }

    private void syncGithubProfile(User user, String nickname, String avatarUrl, String profileUrl) {
        if (user == null) return;
        String resolvedNickname = firstNonBlank(nickname, user.getNickname(), "GitHubUser");
        String resolvedAvatarUrl = firstNonBlank(avatarUrl, user.getAvatarUrl(), pickDefaultAvatarUrl());
        String resolvedProfileUrl = firstNonBlank(profileUrl, user.getGithubProfileUrl());

        user.setNickname(resolvedNickname);
        user.setAvatarUrl(resolvedAvatarUrl);
        user.setGithubProfileUrl(resolvedProfileUrl);
    }
}
