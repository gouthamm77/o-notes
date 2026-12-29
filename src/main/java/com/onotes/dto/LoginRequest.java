package com.onotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Username is required.")
        @Size(max = 30, message = "Invalid username or password.")
        String username,

        @NotBlank(message = "Password is required.")
        @Size(max = 72, message = "Invalid username or password.")
        String password
) {
}
