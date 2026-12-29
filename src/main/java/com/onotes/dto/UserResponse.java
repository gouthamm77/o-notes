package com.onotes.dto;

import com.onotes.model.AppUser;
import com.onotes.security.AuthenticatedUser;

import java.time.Instant;

public record UserResponse(Long id, String username, Instant createdAt) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getCreatedAt());
    }

    public static UserResponse from(AuthenticatedUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getCreatedAt());
    }
}
