package com.onotes.service;

import com.onotes.dto.NoteRequest;
import com.onotes.dto.NoteResponse;
import com.onotes.dto.NoteUpdateRequest;
import com.onotes.dto.NotesListResponse;
import com.onotes.exception.ApiException;
import com.onotes.model.AppUser;
import com.onotes.model.Note;
import com.onotes.repository.AppUserRepository;
import com.onotes.repository.NoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final AppUserRepository userRepository;

    public NoteService(NoteRepository noteRepository, AppUserRepository userRepository) {
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public NotesListResponse listNotes(Long userId, String rawQuery, String rawStatus) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        Boolean doneFilter = parseStatus(rawStatus);

        List<Note> notes;
        if (query.isEmpty() && doneFilter == null) {
            notes = noteRepository.findAllByUserIdOrderByDoneAscUpdatedAtDesc(userId);
        } else if (query.isEmpty()) {
            notes = noteRepository.findAllByUserIdAndDoneOrderByUpdatedAtDesc(userId, doneFilter);
        } else if (doneFilter == null) {
            notes = noteRepository.searchByUserId(userId, query);
        } else {
            notes = noteRepository.searchByUserIdAndDone(userId, doneFilter, query);
        }

        long total = noteRepository.countByUserId(userId);
        long done = noteRepository.countByUserIdAndDone(userId, true);
        long active = total - done;

        return new NotesListResponse(
                notes.stream().map(NoteResponse::from).toList(),
                total,
                active,
                done
        );
    }

    @Transactional(readOnly = true)
    public NoteResponse getNote(Long userId, Long noteId) {
        return NoteResponse.from(findOwnedNote(userId, noteId));
    }

    @Transactional
    public NoteResponse createNote(Long userId, NoteRequest request) {
        AppUser owner = userRepository.getReferenceById(userId);
        String title = request.title().trim();
        String content = request.content() == null ? "" : request.content().trim();
        boolean done = Boolean.TRUE.equals(request.done());

        Note saved = noteRepository.save(new Note(owner, title, content, done));
        return NoteResponse.from(saved);
    }

    @Transactional
    public NoteResponse replaceNote(Long userId, Long noteId, NoteRequest request) {
        Note note = findOwnedNote(userId, noteId);
        note.setTitle(request.title().trim());
        note.setContent(request.content() == null ? "" : request.content().trim());
        if (request.done() != null) {
            note.setDone(request.done());
        }
        return NoteResponse.from(noteRepository.save(note));
    }

    @Transactional
    public NoteResponse patchNote(Long userId, Long noteId, NoteUpdateRequest request) {
        Note note = findOwnedNote(userId, noteId);

        if (request.title() != null) {
            String trimmedTitle = request.title().trim();
            if (trimmedTitle.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Title cannot be empty.");
            }
            note.setTitle(trimmedTitle);
        }
        if (request.content() != null) {
            note.setContent(request.content().trim());
        }
        if (request.done() != null) {
            note.setDone(request.done());
        }

        return NoteResponse.from(noteRepository.save(note));
    }

    @Transactional
    public void deleteNote(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        noteRepository.delete(note);
    }

    private Note findOwnedNote(Long userId, Long noteId) {
        return noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found."));
    }

    private Boolean parseStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return null;
        }
        return switch (rawStatus.trim().toLowerCase(Locale.ROOT)) {
            case "all" -> null;
            case "active" -> Boolean.FALSE;
            case "done" -> Boolean.TRUE;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Status must be all, active, or done.");
        };
    }
}
