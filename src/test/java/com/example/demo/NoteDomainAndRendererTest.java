package com.example.demo;

import com.example.demo.features.notes.domain.Note;
import com.example.demo.features.notes.domain.NoteFormat;
import com.example.demo.features.notes.infrastructure.CommonMarkSanitizedRenderer;
import com.example.demo.features.notes.infrastructure.MarkdownRenderStrategy;
import com.example.demo.features.notes.infrastructure.PlainTextRenderStrategy;
import com.example.demo.features.notes.service.ContentRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class NoteDomainAndRendererTest {

    private final ContentRenderer renderer = new CommonMarkSanitizedRenderer(
            List.of(new MarkdownRenderStrategy(), new PlainTextRenderStrategy())
    );

    @ParameterizedTest
    @ValueSource(strings = {
            "<script>alert(1)</script>",
            "<img src=x onerror=alert(1)>",
            "[click me](javascript:alert(1))",
            "<a href='data:text/html,<script>alert(1)</script>'>x</a>",
            "<iframe src='https://evil.example'></iframe>"
    })
    void markdownRendererEscapesXssVectors(String maliciousInput) {
        String html = renderer.render(maliciousInput, NoteFormat.MARKDOWN);
        String lower = html.toLowerCase();
        assertFalse(lower.contains("<script"));
        assertFalse(lower.contains("<img"));
        assertFalse(lower.contains("<iframe"));
        assertFalse(lower.contains("href=\"javascript:"));
        assertFalse(lower.contains("href=\"data:"));
    }



    @Test
    void taskListCheckboxesAreAllowedWhilePasswordInputsAreEscaped() {
        String md = "- [x] Done\n- [ ] Todo\n<input type=\"password\" value=\"secret\">";
        String html = renderer.render(md, NoteFormat.MARKDOWN);
        assertTrue(html.contains("<input type=\"checkbox\""));
        assertFalse(html.contains("<input type=\"password\""));
        assertTrue(html.contains("&lt;input type=&quot;password&quot;"));
    }


    @Test
    void plainTextFormatEscapesHtmlInsteadOfRenderingMarkdown() {
        String raw = "# Not a heading\n<b>Not bold</b>";
        String html = renderer.render(raw, NoteFormat.PLAIN_TEXT);
        assertEquals("<pre># Not a heading\n&lt;b&gt;Not bold&lt;/b&gt;</pre>", html);
    }

    @Test
    void noteEntityEnforcesTrimAndBoundaryInvariants() {
        String maxTitle = "a".repeat(Note.MAX_TITLE_LENGTH);
        Note note = Note.createNew("  " + maxTitle + "  ", "  valid body  ", null);

        assertEquals(maxTitle, note.getTitle());
        assertEquals("valid body", note.getContent());
        assertEquals(NoteFormat.MARKDOWN, note.getFormat());

        assertThrows(IllegalArgumentException.class,
                () -> Note.createNew("a".repeat(Note.MAX_TITLE_LENGTH + 1), "body", NoteFormat.MARKDOWN));
        assertThrows(IllegalArgumentException.class,
                () -> Note.createNew("   \t\n  ", "body", NoteFormat.MARKDOWN));
        assertThrows(IllegalArgumentException.class,
                () -> Note.createNew("title", "b".repeat(Note.MAX_CONTENT_LENGTH + 1), NoteFormat.MARKDOWN));
    }

    @Test
    void noteFormatRejectsBinaryOrUnsupportedExtensions() {
        assertEquals(NoteFormat.MARKDOWN, NoteFormat.fromFilename("NOTES.MD"));
        assertEquals(NoteFormat.PLAIN_TEXT, NoteFormat.fromFilename("todo.txt"));
        assertEquals(NoteFormat.PLAIN_TEXT, NoteFormat.fromFilename("extensionless"));
        assertThrows(IllegalArgumentException.class, () -> NoteFormat.fromFilename("payload.exe"));
        assertThrows(IllegalArgumentException.class, () -> NoteFormat.fromFilename("image.png"));
    }
}
