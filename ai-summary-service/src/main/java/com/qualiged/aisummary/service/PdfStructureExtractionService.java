package com.qualiged.aisummary.service;

import com.qualiged.aisummary.config.AiSummaryProperties;
import com.qualiged.aisummary.exception.AiSummaryException;
import com.qualiged.aisummary.model.PdfHeading;
import com.qualiged.aisummary.model.PdfStructure;
import com.qualiged.aisummary.pdf.HeadingExtractionStripper;
import com.qualiged.aisummary.pdf.HeadingExtractionStripper.LineSample;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PdfStructureExtractionService {

    private final AiSummaryProperties properties;

    public PdfStructure extractStructure(String requestId, byte[] pdfBytes, String originalFilename) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("Aucun fichier PDF fourni.");
        }
        String name = originalFilename != null ? originalFilename.toLowerCase() : "";
        if (!name.endsWith(".pdf")) {
            throw new IllegalArgumentException("Seuls les fichiers PDF sont acceptés.");
        }

        long start = System.currentTimeMillis();
        log.info("[{}] STEP 1/4 — PDF structure extraction start ({} bytes)", requestId, pdfBytes.length);

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            int totalPages = document.getNumberOfPages();
            int maxPages = Math.max(1, properties.getMaxPdfPages());

            List<PdfHeading> fromOutline = extractFromOutline(document, maxPages);
            List<PdfHeading> headings;
            String title = null;

            if (!fromOutline.isEmpty()) {
                headings = fromOutline;
                title = headings.get(0).getText();
                log.info("[{}] STEP 1/4 — Structure from PDF bookmarks: {} headings",
                        requestId, headings.size());
            } else {
                headings = extractFromFontSizes(document, maxPages);
                if (!headings.isEmpty()) {
                    title = headings.get(0).getText();
                }
                log.info("[{}] STEP 1/4 — Structure from font-size heuristics: {} headings",
                        requestId, headings.size());
            }

            headings = deduplicateAndCap(headings);

            if (headings.isEmpty()) {
                throw new AiSummaryException(
                        "Aucun titre ni intertitre détecté dans ce PDF. "
                                + "Utilisez un document avec signets (sommaire) ou des titres en police plus grande.");
            }

            PdfStructure structure = PdfStructure.builder()
                    .documentTitle(title)
                    .headings(headings)
                    .build();

            log.info("[{}] STEP 1/4 — Structure extraction done in {} ms (pages {}/{}, {} headings, ~{} chars for AI)",
                    requestId,
                    System.currentTimeMillis() - start,
                    Math.min(totalPages, maxPages),
                    totalPages,
                    headings.size(),
                    structure.toOutlineText().length());
            return structure;
        } catch (IOException ex) {
            log.error("[{}] STEP 1/4 — Structure extraction failed: {}", requestId, ex.getMessage());
            throw new AiSummaryException("Lecture du PDF impossible : " + ex.getMessage(), ex);
        }
    }

    private List<PdfHeading> extractFromOutline(PDDocument document, int maxPages) throws IOException {
        PDDocumentOutline outline = document.getDocumentCatalog().getDocumentOutline();
        if (outline == null) {
            return List.of();
        }
        List<PdfHeading> result = new ArrayList<>();
        walkOutline(document, outline, 1, result, maxPages);
        return result;
    }

    private void walkOutline(
            PDDocument document,
            PDOutlineNode node,
            int level,
            List<PdfHeading> result,
            int maxPages) throws IOException {
        PDOutlineItem item = node.getFirstChild();
        while (item != null) {
            String title = item.getTitle();
            if (title != null && !title.isBlank() && !HeadingExtractionStripper.isNoiseLine(title.trim())) {
                int page = resolvePageNumber(document, item);
                if (page <= maxPages) {
                    result.add(PdfHeading.builder()
                            .level(level)
                            .text(title.trim())
                            .page(page)
                            .source("OUTLINE")
                            .build());
                }
            }
            if (item.hasChildren()) {
                walkOutline(document, item, level + 1, result, maxPages);
            }
            item = item.getNextSibling();
        }
    }

    private int resolvePageNumber(PDDocument document, PDOutlineItem item) throws IOException {
        var page = item.findDestinationPage(document);
        if (page == null) {
            return 1;
        }
        return document.getPages().indexOf(page) + 1;
    }

    private List<PdfHeading> extractFromFontSizes(PDDocument document, int maxPages) throws IOException {
        HeadingExtractionStripper stripper = new HeadingExtractionStripper();
        stripper.setStartPage(1);
        stripper.setEndPage(Math.min(document.getNumberOfPages(), maxPages));
        stripper.getText(document);

        List<LineSample> merged = HeadingExtractionStripper.mergeLineFragments(stripper.getLines());
        if (merged.isEmpty()) {
            return List.of();
        }

        List<Float> sizes = merged.stream().map(LineSample::fontSizePt).sorted().toList();
        float bodyFont = sizes.get(sizes.size() / 2);
        float h1Threshold = bodyFont * 1.45f;
        float h2Threshold = bodyFont * 1.22f;
        float h3Threshold = bodyFont * 1.08f;

        List<PdfHeading> headings = new ArrayList<>();
        for (LineSample line : merged) {
            if (line.fontSizePt() < h3Threshold) {
                continue;
            }
            if (HeadingExtractionStripper.isNoiseLine(line.text())) {
                continue;
            }
            int level = 3;
            if (line.fontSizePt() >= h1Threshold) {
                level = 1;
            } else if (line.fontSizePt() >= h2Threshold) {
                level = 2;
            }
            headings.add(PdfHeading.builder()
                    .level(level)
                    .text(line.text())
                    .page(line.page())
                    .source("FONT")
                    .build());
        }
        return headings;
    }

    private List<PdfHeading> deduplicateAndCap(List<PdfHeading> input) {
        Set<String> seen = new LinkedHashSet<>();
        List<PdfHeading> unique = new ArrayList<>();
        int maxHeadings = Math.max(5, properties.getMaxHeadings());
        int maxLineChars = Math.max(40, properties.getMaxHeadingLineChars());

        for (PdfHeading heading : input.stream()
                .sorted(Comparator.comparingInt(PdfHeading::getPage).thenComparingInt(PdfHeading::getLevel))
                .toList()) {
            String text = truncateLine(heading.getText(), maxLineChars);
            String key = text.toLowerCase();
            if (seen.add(key)) {
                unique.add(PdfHeading.builder()
                        .level(heading.getLevel())
                        .text(text)
                        .page(heading.getPage())
                        .source(heading.getSource())
                        .build());
            }
            if (unique.size() >= maxHeadings) {
                break;
            }
        }
        return unique;
    }

    private static String truncateLine(String text, int maxChars) {
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars).trim() + "…";
    }
}
