package com.onotes.dto;

import com.onotes.model.Note;

import java.time.Instant;

public record NoteResponse(
        Long id,
        String title,
        String content,
        boolean done,
        Instant createdAt,
        Instant updatedAt
) {
    public static NoteResponse from(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.isDone(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
