package com.example.demo.features.notes.service;

import com.example.demo.features.notes.domain.NoteFormat;

public interface ContentRenderer {
    String render(String content, NoteFormat format);
}
