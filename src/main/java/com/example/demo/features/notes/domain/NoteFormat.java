package com.example.demo.features.notes.domain;

import java.util.Locale;
import java.util.Set;

public enum NoteFormat {
    MARKDOWN,
    PLAIN_TEXT;

    private static final Set<String> MARKDOWN_EXTENSIONS = Set.of(".md", ".markdown");
    private static final Set<String> TEXT_EXTENSIONS = Set.of(".txt", ".text", ".log", ".csv", ".json");

    public static NoteFormat fromFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return PLAIN_TEXT;
        }
        String lower = filename.toLowerCase(Locale.ROOT);
        int dotIndex = lower.lastIndexOf('.');
        if (dotIndex < 0) {
            return PLAIN_TEXT;
        }
        String extension = lower.substring(dotIndex);
        if (MARKDOWN_EXTENSIONS.contains(extension)) {
            return MARKDOWN;
        }
        if (TEXT_EXTENSIONS.contains(extension)) {
            return PLAIN_TEXT;
        }
        throw new IllegalArgumentException("Unsupported file extension: " + extension);
    }

    public static NoteFormat fromContentType(String contentType) {
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).contains("markdown")) {
            return MARKDOWN;
        }
        return PLAIN_TEXT;
    }
}
