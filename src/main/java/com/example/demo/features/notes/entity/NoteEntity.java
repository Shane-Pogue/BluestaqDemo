package com.example.demo.features.notes.entity;

import com.example.demo.features.notes.domain.Note;
import com.example.demo.features.notes.domain.NoteFormat;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notes")
public final class NoteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = Note.MAX_TITLE_LENGTH)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NoteFormat format;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected NoteEntity() {}

    public static NoteEntity fromDomain(Note note) {
        NoteEntity entity = new NoteEntity();
        entity.id = note.getId();
        entity.title = note.getTitle();
        entity.content = note.getContent();
        entity.format = note.getFormat();
        entity.version = note.getVersion();
        entity.createdAt = note.getCreatedAt();
        entity.updatedAt = note.getUpdatedAt();
        return entity;
    }

    public Note toDomain() {
        return new Note(id, title, content, format, version, createdAt, updatedAt);
    }
}
