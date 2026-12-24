package com.example.demo.features.notes.infrastructure;

import com.example.demo.features.notes.domain.NoteFormat;

public interface FormatRenderStrategy {
    NoteFormat supportedFormat();
    String render(String content);
}
