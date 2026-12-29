package com.onotes.dto;

import java.util.List;

public record NotesListResponse(
        List<NoteResponse> notes,
        long totalCount,
        long activeCount,
        long doneCount
) {
}
