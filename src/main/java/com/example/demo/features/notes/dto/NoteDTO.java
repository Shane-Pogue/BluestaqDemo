package com.example.demo.features.notes.dto;

import com.example.demo.features.notes.domain.Note;
import com.example.demo.features.notes.domain.NoteFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record NoteDTO(
        Long id,

        @NotBlank(groups = {OnCreate.class, OnUpdate.class}, message = "Title is required")
        @Size(max = Note.MAX_TITLE_LENGTH, groups = {OnCreate.class, OnUpdate.class})
        String title,

        @NotBlank(groups = {OnCreate.class, OnUpdate.class}, message = "Content is required")
        @Size(max = Note.MAX_CONTENT_LENGTH, groups = {OnCreate.class, OnUpdate.class})
        String content,

        String renderedHtml,

        NoteFormat format,

        @NotNull(groups = OnUpdate.class, message = "Version is required for updates")
        Long version,

        Instant createdAt,

        Instant updatedAt
) {
    public interface OnCreate {}
    public interface OnUpdate {}

    public Note toNewDomain() {
        return Note.createNew(title, content, format);
    }

    public static NoteDTO from(Note note, String renderedHtml) {
        return new NoteDTO(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                renderedHtml,
                note.getFormat(),
                note.getVersion(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
