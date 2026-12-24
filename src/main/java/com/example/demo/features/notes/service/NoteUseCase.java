package com.example.demo.features.notes.service;

import com.example.demo.features.notes.domain.NoteFormat;
import com.example.demo.features.notes.dto.NoteDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NoteUseCase {
    Page<NoteDTO> getNotes(String searchQuery, Pageable pageable);
    NoteDTO getNoteById(Long noteId);
    NoteDTO createNote(NoteDTO request);
    NoteDTO createFromRawText(String rawBody, NoteFormat format);
    NoteDTO importTextContent(String filename, byte[] rawBytes);
    NoteDTO updateNote(Long noteId, NoteDTO request);
    void deleteNote(Long noteId);
}
