package com.example.demo.shared.error;

public final class NoteNotFoundException extends RuntimeException {
    public NoteNotFoundException(Long noteId) {
        super("Note not found with id: " + noteId);
    }
}
