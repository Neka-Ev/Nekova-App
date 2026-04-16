package com.nekova.backend.dto;

import com.nekova.backend.entity.Role;
import lombok.Data;

@Data
public class RegisterRequest {
    private String email;
    private String password;
    private String nickname;
    private Role role;
    private String code; // verification code
}
