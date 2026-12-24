package com.example.demo.features.notes.infrastructure;

import com.example.demo.features.notes.domain.NoteFormat;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.task.list.items.TaskListItemsExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MarkdownRenderStrategy implements FormatRenderStrategy {

    private static final List<Extension> EXTENSIONS = List.of(
            TablesExtension.create(),
            TaskListItemsExtension.create()
    );

    private final Parser parser = Parser.builder().extensions(EXTENSIONS).build();
    private final HtmlRenderer renderer = HtmlRenderer.builder()
            .extensions(EXTENSIONS)
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    @Override
    public NoteFormat supportedFormat() {
        return NoteFormat.MARKDOWN;
    }

    @Override
    public String render(String content) {
        return renderer.render(parser.parse(content));
    }
}
