package com.onotes.controller;

import com.onotes.dto.NoteRequest;
import com.onotes.dto.NoteResponse;
import com.onotes.dto.NoteUpdateRequest;
import com.onotes.dto.NotesListResponse;
import com.onotes.security.AuthenticatedUser;
import com.onotes.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    public NotesListResponse list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "status", defaultValue = "all") String status
    ) {
        return noteService.listNotes(user.getId(), query, status);
    }

    @GetMapping("/{id}")
    public NoteResponse get(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        return noteService.getNote(user.getId(), id);
    }

    @PostMapping
    public ResponseEntity<NoteResponse> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody NoteRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(noteService.createNote(user.getId(), request));
    }

    @PutMapping("/{id}")
    public NoteResponse replace(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody NoteRequest request
    ) {
        return noteService.replaceNote(user.getId(), id, request);
    }

    @PatchMapping("/{id}")
    public NoteResponse patch(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody NoteUpdateRequest request
    ) {
        return noteService.patchNote(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        noteService.deleteNote(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
