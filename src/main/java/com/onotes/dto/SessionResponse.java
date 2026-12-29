package com.onotes.dto;

public record SessionResponse(boolean authenticated, UserResponse user) {
}
