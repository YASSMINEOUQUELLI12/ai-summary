package com.qualiged.aisummary.pdf;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

/**
 * Collecte les lignes du PDF avec leur taille de police pour détecter titres / intertitres.
 */
public class HeadingExtractionStripper extends PDFTextStripper {

    private final List<LineSample> lines = new ArrayList<>();

    public HeadingExtractionStripper() throws IOException {
        super();
    }

    @Override
    protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
        if (text == null || text.isBlank() || textPositions == null || textPositions.isEmpty()) {
            return;
        }
        String trimmed = text.trim();
        if (trimmed.length() < 2 || isNoiseLine(trimmed)) {
            return;
        }
        float maxFont = 0f;
        float y = textPositions.get(0).getYDirAdj();
        for (TextPosition position : textPositions) {
            maxFont = Math.max(maxFont, position.getFontSizeInPt());
        }
        lines.add(new LineSample(getCurrentPageNo(), y, maxFont, trimmed));
    }

    public List<LineSample> getLines() {
        return lines;
    }

    public static boolean isNoiseLine(String text) {
        if (text.matches("^\\d{1,4}$")) {
            return true;
        }
        if (text.matches("^Page\\s+\\d+.*$")) {
            return true;
        }
        return text.length() > 220;
    }

    public record LineSample(int page, float y, float fontSizePt, String text) {}

    public static List<LineSample> mergeLineFragments(List<LineSample> raw) {
        Map<String, LineSample> merged = new LinkedHashMap<>();
        for (LineSample sample : raw) {
            String key = sample.page() + ":" + Math.round(sample.y() * 2);
            LineSample existing = merged.get(key);
            if (existing == null) {
                merged.put(key, sample);
            } else {
                merged.put(key, new LineSample(
                        existing.page(),
                        existing.y(),
                        Math.max(existing.fontSizePt(), sample.fontSizePt()),
                        (existing.text() + " " + sample.text()).trim()));
            }
        }
        return merged.values().stream()
                .sorted(Comparator.comparingInt(LineSample::page).thenComparing(LineSample::y))
                .toList();
    }
}
