package com.qualiged.aisummary.service;

import com.qualiged.aisummary.api.dto.SummaryResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSummaryService {

    private final PdfStructureExtractionService pdfStructureExtractionService;
    private final OllamaSummaryService ollamaSummaryService;

    public SummaryResponse summarizePdf(String requestId, byte[] pdfBytes, String originalFilename) {
        long totalStart = System.currentTimeMillis();
        log.info("[{}] === AI Summary pipeline START (structure → headings only) ===", requestId);

        var structure = pdfStructureExtractionService.extractStructure(requestId, pdfBytes, originalFilename);

        ollamaSummaryService.verifyOllama(requestId);

        String summary = ollamaSummaryService.summarizeHeadings(requestId, structure);

        log.info("[{}] STEP 4/4 — Building response", requestId);
        SummaryResponse response = SummaryResponse.builder()
                .success(true)
                .summary(summary)
                .build();

        log.info("[{}] === AI Summary pipeline END — total {} ms ===",
                requestId, System.currentTimeMillis() - totalStart);
        return response;
    }
}
