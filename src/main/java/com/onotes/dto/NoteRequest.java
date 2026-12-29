package com.onotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank(message = "Title is required.")
        @Size(max = 160, message = "Title must be 160 characters or fewer.")
        String title,

        @Size(max = 10000, message = "Note content must be 10,000 characters or fewer.")
        String content,

        Boolean done
) {
}
