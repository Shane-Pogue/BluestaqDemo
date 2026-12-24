package com.example.demo.features.notes.infrastructure;

import com.example.demo.features.notes.domain.NoteFormat;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

@Component
public class PlainTextRenderStrategy implements FormatRenderStrategy {

    @Override
    public NoteFormat supportedFormat() {
        return NoteFormat.PLAIN_TEXT;
    }

    @Override
    public String render(String content) {
        return "<pre>" + HtmlUtils.htmlEscape(content) + "</pre>";
    }
}
