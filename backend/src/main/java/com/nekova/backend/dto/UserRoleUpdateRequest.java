package com.nekova.backend.dto;

import com.nekova.backend.entity.Role;
import lombok.Data;

@Data
public class UserRoleUpdateRequest {
    private Role role;
}
