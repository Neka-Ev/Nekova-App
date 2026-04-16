package com.nekova.backend.developer.service;

import com.nekova.backend.developer.dto.DeveloperIdentityResponse;
import com.nekova.backend.entity.Role;
import com.nekova.backend.entity.User;
import com.nekova.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DeveloperIdentityService {

    private final UserRepository userRepository;

    public User requireDeveloper(Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.getRole() != Role.DEVELOPER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Current user is not DEVELOPER");
        }
        return user;
    }

    public DeveloperIdentityResponse getIdentity(Long userId) {
        User user = requireDeveloper(userId);
        return DeveloperIdentityResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .role(user.getRole())
                .developer(true)
                .build();
    }
}

