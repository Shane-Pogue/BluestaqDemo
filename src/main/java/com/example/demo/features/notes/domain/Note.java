package com.example.demo.features.notes.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class Note {

    public static final int MAX_TITLE_LENGTH = 150;
    public static final int MAX_CONTENT_LENGTH = 50_000;

    private final Long id;

    @NotBlank
    @Size(max = MAX_TITLE_LENGTH)
    private String title;

    @NotBlank
    @Size(max = MAX_CONTENT_LENGTH)
    private String content;

    private NoteFormat format;
    private final Long version;
    private final Instant createdAt;
    private Instant updatedAt;

    public Note(Long id, String title, String content, NoteFormat format, Long version, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        updateDetails(title, content, format);
    }

    public static Note createNew(String title, String content, NoteFormat format) {
        Instant now = Instant.now();
        return new Note(null, title, content, format, 0L, now, now);
    }

    public static Note createFromRawText(String rawBody, NoteFormat format) {
        if (rawBody == null || rawBody.isBlank()) {
            throw new IllegalArgumentException("Raw note body cannot be empty");
        }
        String extractedTitle = rawBody.lines()
                .map(line -> line.trim().replaceFirst("^#+\\s*", "").trim())
                .filter(line -> !line.isEmpty())
                .findFirst()
                .orElse("Untitled Note");

        String boundedTitle = extractedTitle.length() > MAX_TITLE_LENGTH
                ? extractedTitle.substring(0, MAX_TITLE_LENGTH)
                : extractedTitle;

        return createNew(boundedTitle, rawBody, format);
    }

    public void updateDetails(String title, String content, NoteFormat format) {
        if (title == null || title.isBlank() || title.trim().length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("Title must be between 1 and " + MAX_TITLE_LENGTH + " characters");
        }
        if (content == null || content.isBlank() || content.trim().length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("Content must be between 1 and " + MAX_CONTENT_LENGTH + " characters");
        }
        this.title = title.trim();
        this.content = content.trim();
        this.format = (format != null) ? format : NoteFormat.MARKDOWN;
        this.updatedAt = Instant.now();
    }

    public boolean hasVersion(Long expectedVersion) {
        return expectedVersion != null && expectedVersion.equals(this.version);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public NoteFormat getFormat() { return format; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
