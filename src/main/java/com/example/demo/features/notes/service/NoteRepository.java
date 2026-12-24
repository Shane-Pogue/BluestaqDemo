package com.example.demo.features.notes.service;

import com.example.demo.features.notes.domain.Note;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface NoteRepository {
    Page<Note> findAllOrdered(Pageable pageable);
    Page<Note> searchByText(String escapedQuery, Pageable pageable);
    Optional<Note> findById(Long noteId);
    Note save(Note note);
    void delete(Note note);
}
