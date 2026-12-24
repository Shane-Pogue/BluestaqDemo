package com.example.demo.features.notes.service;

import com.example.demo.features.notes.domain.Note;
import com.example.demo.features.notes.domain.NoteFormat;
import com.example.demo.features.notes.dto.NoteDTO;
import com.example.demo.shared.error.NoteNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

@Service
@Transactional(readOnly = true)
public class NoteService implements NoteUseCase {

    private final NoteRepository noteRepository;
    private final ContentRenderer contentRenderer;

    public NoteService(NoteRepository noteRepository, ContentRenderer contentRenderer) {
        this.noteRepository = noteRepository;
        this.contentRenderer = contentRenderer;
    }

    @Override
    public Page<NoteDTO> getNotes(String searchQuery, Pageable pageable) {
        Page<Note> page = (searchQuery == null || searchQuery.isBlank())
                ? noteRepository.findAllOrdered(pageable)
                : noteRepository.searchByText(escapeLikeWildcards(searchQuery.trim()), pageable);
        return page.map(this::toDto);
    }

    @Override
    public NoteDTO getNoteById(Long noteId) {
        return toDto(findExistingOrThrow(noteId));
    }

    @Override
    @Transactional
    public NoteDTO createNote(NoteDTO request) {
        Note saved = noteRepository.save(request.toNewDomain());
        return toDto(saved);
    }

    @Override
    @Transactional
    public NoteDTO createFromRawText(String rawBody, NoteFormat format) {
        Note saved = noteRepository.save(Note.createFromRawText(rawBody, format));
        return toDto(saved);
    }

    @Override
    @Transactional
    public NoteDTO importTextContent(String filename, byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }
        NoteFormat format = NoteFormat.fromFilename(filename);
        String decodedContent = decodeStrictUtf8(rawBytes);
        String resolvedTitle = resolveTitleFromFilename(filename);
        Note saved = noteRepository.save(Note.createNew(resolvedTitle, decodedContent, format));
        return toDto(saved);
    }

    @Override
    @Transactional
    public NoteDTO updateNote(Long noteId, NoteDTO request) {
        Note existing = findExistingOrThrow(noteId);
        if (!existing.hasVersion(request.version())) {
            throw new ObjectOptimisticLockingFailureException(Note.class, noteId);
        }
        existing.updateDetails(request.title(), request.content(), request.format());
        return toDto(noteRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteNote(Long noteId) {
        Note existing = findExistingOrThrow(noteId);
        noteRepository.delete(existing);
    }

    private NoteDTO toDto(Note note) {
        return NoteDTO.from(note, contentRenderer.render(note.getContent(), note.getFormat()));
    }

    private Note findExistingOrThrow(Long noteId) {
        return noteRepository.findById(noteId)
                .orElseThrow(() -> new NoteNotFoundException(noteId));
    }

    private String resolveTitleFromFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "Imported Note";
        }
        String stripped = filename.replaceFirst("\\.[^.]+$", "").trim();
        if (stripped.isEmpty()) {
            return "Imported Note";
        }
        return stripped.length() > Note.MAX_TITLE_LENGTH
                ? stripped.substring(0, Note.MAX_TITLE_LENGTH)
                : stripped;
    }

    private String decodeStrictUtf8(byte[] rawBytes) {
        try {
            var decoder = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT);
            return decoder.decode(ByteBuffer.wrap(rawBytes)).toString();
        } catch (CharacterCodingException ex) {
            throw new IllegalArgumentException("Uploaded file must be valid UTF-8 text", ex);
        }
    }

    private String escapeLikeWildcards(String rawInput) {
        return rawInput
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
