package com.qualiged.aisummary.service;

import com.qualiged.aisummary.client.OllamaClient;
import com.qualiged.aisummary.model.PdfStructure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Façade métier vers {@link OllamaClient} (WebClient + timeouts).
 */
@Service
@RequiredArgsConstructor
public class OllamaSummaryService {

    private final OllamaClient ollamaClient;

    public void verifyOllama(String requestId) {
        ollamaClient.verifyReachable(requestId);
    }

    public String summarizeHeadings(String requestId, PdfStructure structure) {
        return ollamaClient.generateSummaryFromHeadings(requestId, structure);
    }
}
