package com.qualiged.aisummary.model;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PdfStructure {

    String documentTitle;
    List<PdfHeading> headings;

    public boolean hasHeadings() {
        return headings != null && !headings.isEmpty();
    }

    public String toOutlineText() {
        StringBuilder sb = new StringBuilder();
        if (documentTitle != null && !documentTitle.isBlank()) {
            sb.append("# ").append(documentTitle.trim()).append('\n');
        }
        if (headings == null || headings.isEmpty()) {
            return sb.toString().trim();
        }
        for (PdfHeading heading : headings) {
            int level = Math.min(6, Math.max(1, heading.getLevel()));
            sb.append("#".repeat(level)).append(' ').append(heading.getText().trim()).append('\n');
        }
        return sb.toString().trim();
    }
}
