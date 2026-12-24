package com.example.demo.features.notes.controller;

import com.example.demo.features.notes.domain.NoteFormat;
import com.example.demo.features.notes.dto.NoteDTO;
import com.example.demo.features.notes.service.NoteUseCase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {

    private final NoteUseCase noteUseCase;

    public NoteController(NoteUseCase noteUseCase) {
        this.noteUseCase = noteUseCase;
    }

    @GetMapping
    public ResponseEntity<Page<NoteDTO>> list(
            @RequestParam(name = "q", required = false) String searchQuery,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(noteUseCase.getNotes(searchQuery, pageable));
    }

    @GetMapping("/{noteId}")
    public ResponseEntity<NoteDTO> get(@PathVariable Long noteId) {
        return ResponseEntity.ok(noteUseCase.getNoteById(noteId));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<NoteDTO> create(@Validated(NoteDTO.OnCreate.class) @RequestBody NoteDTO request) {
        return createdResponse(noteUseCase.createNote(request));
    }

    @PostMapping(path = "/raw", consumes = { MediaType.TEXT_PLAIN_VALUE, "text/markdown", "text/x-markdown" })
    public ResponseEntity<NoteDTO> createRaw(
            @RequestBody String body,
            @RequestHeader(value = "Content-Type", defaultValue = "text/plain") String contentType
    ) {
        NoteFormat format = NoteFormat.fromContentType(contentType);
        return createdResponse(noteUseCase.createFromRawText(body, format));
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<NoteDTO> importFile(@RequestPart("file") MultipartFile file) throws IOException {
        return createdResponse(noteUseCase.importTextContent(file.getOriginalFilename(), file.getBytes()));
    }

    @PutMapping("/{noteId}")
    public ResponseEntity<NoteDTO> update(
            @PathVariable Long noteId,
            @Validated(NoteDTO.OnUpdate.class) @RequestBody NoteDTO request
    ) {
        return ResponseEntity.ok(noteUseCase.updateNote(noteId, request));
    }

    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> delete(@PathVariable Long noteId) {
        noteUseCase.deleteNote(noteId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{noteId}/export")
    public ResponseEntity<byte[]> exportNote(@PathVariable Long noteId) {
        NoteDTO note = noteUseCase.getNoteById(noteId);
        String extension = (note.format() == NoteFormat.PLAIN_TEXT) ? ".txt" : ".md";
        String safeFilename = note.title().replaceAll("[^a-zA-Z0-9._-]", "_") + extension;
        MediaType mediaType = (note.format() == NoteFormat.PLAIN_TEXT)
                ? MediaType.TEXT_PLAIN
                : MediaType.parseMediaType("text/markdown; charset=UTF-8");

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeFilename + "\"")
                .body(note.content().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }


    private ResponseEntity<NoteDTO> createdResponse(NoteDTO created) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/notes/{noteId}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }
}
