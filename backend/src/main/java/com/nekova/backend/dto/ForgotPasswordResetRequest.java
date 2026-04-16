package com.nekova.backend.dto;

import lombok.Data;

@Data
public class ForgotPasswordResetRequest {
    private String email;
    private String code;
    private String newPassword;
    private String confirmPassword;
}

