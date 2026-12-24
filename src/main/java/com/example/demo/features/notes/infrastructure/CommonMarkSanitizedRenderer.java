package com.example.demo.features.notes.infrastructure;

import com.example.demo.features.notes.domain.NoteFormat;
import com.example.demo.features.notes.service.ContentRenderer;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class CommonMarkSanitizedRenderer implements ContentRenderer {

    private final Map<NoteFormat, FormatRenderStrategy> strategies;

    public CommonMarkSanitizedRenderer(List<FormatRenderStrategy> strategyList) {
        Map<NoteFormat, FormatRenderStrategy> map = new EnumMap<>(NoteFormat.class);
        for (FormatRenderStrategy strategy : strategyList) {
            map.put(strategy.supportedFormat(), strategy);
        }
        this.strategies = Map.copyOf(map);
    }

    @Override
    public String render(String content, NoteFormat format) {
        if (content == null) {
            return "";
        }
        FormatRenderStrategy strategy = strategies.get(format != null ? format : NoteFormat.MARKDOWN);
        if (strategy == null) {
            throw new IllegalStateException("No render strategy registered for format: " + format);
        }
        return strategy.render(content);
    }
}
