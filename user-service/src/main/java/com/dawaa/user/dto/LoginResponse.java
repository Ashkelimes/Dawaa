package com.dawaa.user.dto;

import com.dawaa.common.annotation.Role;

public record LoginResponse(
        String token,
        Role role,
        Long userId
) {
    @Override
    public String toString() {
        return "LoginResponse[token=REDACTED]";
    }
}
