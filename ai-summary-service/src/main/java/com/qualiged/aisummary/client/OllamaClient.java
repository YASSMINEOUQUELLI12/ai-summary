package com.qualiged.aisummary.client;

import com.qualiged.aisummary.api.dto.OllamaGenerateRequest;
import com.qualiged.aisummary.api.dto.OllamaGenerateResponse;
import com.qualiged.aisummary.api.dto.OllamaOptions;
import com.qualiged.aisummary.config.AiSummaryProperties;
import com.qualiged.aisummary.exception.AiSummaryException;
import com.qualiged.aisummary.model.PdfStructure;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
@Slf4j
@Component
@RequiredArgsConstructor
public class OllamaClient {

    private final WebClient ollamaWebClient;
    private final AiSummaryProperties properties;

    /**
     * Vérifie qu'Ollama répond avant d'envoyer un gros prompt (échec rapide si injoignable).
     */
    public void verifyReachable(String requestId) {
        long start = System.currentTimeMillis();
        log.info("[{}] STEP 2a/4 — Ping Ollama GET /api/tags (timeout {}s)...",
                requestId, properties.getOllamaPingTimeoutSeconds());
        try {
            ollamaWebClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(properties.getOllamaPingTimeoutSeconds()))
                    .block();
            log.info("[{}] STEP 2a/4 — Ollama reachable in {} ms", requestId, System.currentTimeMillis() - start);
        } catch (Exception ex) {
            log.error("[{}] STEP 2a/4 — Ollama unreachable after {} ms: {}",
                    requestId, System.currentTimeMillis() - start, ex.getMessage());
            throw new AiSummaryException(buildUnreachableMessage(), ex);
        }
    }

    public String generateSummaryFromHeadings(String requestId, PdfStructure structure) {
        String outline = truncateOutline(structure.toOutlineText());
        String prompt =
                "Tu es un assistant documentaire. Voici UNIQUEMENT la structure d'un PDF "
                        + "(titres et intertitres, pas le corps du texte).\n"
                        + "Rédige en français un résumé de 5 à 8 phrases courtes qui explique le sujet "
                        + "et l'organisation du document à partir de ces titres seulement.\n"
                        + "N'invente pas de faits absents des titres. Style professionnel.\n\n"
                        + outline;

        OllamaOptions options = OllamaOptions.builder()
                .numPredict(properties.getNumPredict())
                .numCtx(properties.getNumCtx())
                .temperature(properties.getTemperature())
                .build();

        OllamaGenerateRequest request = new OllamaGenerateRequest(
                properties.getModel(), prompt, false, options);

        long start = System.currentTimeMillis();
        log.info("[{}] STEP 3/4 — POST /api/generate (headings only) model={} headings={} promptChars={} num_predict={} readTimeout={}s",
                requestId,
                properties.getModel(),
                structure.getHeadings().size(),
                outline.length(),
                properties.getNumPredict(),
                properties.getReadTimeoutSeconds());

        try {
            OllamaGenerateResponse body = ollamaWebClient.post()
                    .uri("/api/generate")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(OllamaGenerateResponse.class)
                    .timeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                    .block();

            long elapsed = System.currentTimeMillis() - start;
            if (body == null) {
                log.error("[{}] STEP 3/4 — Ollama returned null body after {} ms", requestId, elapsed);
                throw new AiSummaryException("Réponse vide du service Ollama.");
            }
            if (body.getError() != null && !body.getError().isBlank()) {
                log.error("[{}] STEP 3/4 — Ollama error after {} ms: {}", requestId, elapsed, body.getError());
                throw new AiSummaryException("Ollama : " + body.getError());
            }
            if (body.getResponse() == null || body.getResponse().isBlank()) {
                log.error("[{}] STEP 3/4 — Ollama empty response after {} ms", requestId, elapsed);
                throw new AiSummaryException("Le modèle n'a pas généré de résumé.");
            }
            log.info("[{}] STEP 3/4 — Ollama completed in {} ms, summaryChars={}",
                    requestId, elapsed, body.getResponse().trim().length());
            return body.getResponse().trim();
        } catch (AiSummaryException ex) {
            throw ex;
        } catch (WebClientResponseException ex) {
            log.error("[{}] STEP 3/4 — Ollama HTTP {} after {} ms: {}",
                    requestId, ex.getStatusCode(), System.currentTimeMillis() - start, ex.getResponseBodyAsString());
            throw new AiSummaryException("Ollama HTTP " + ex.getStatusCode().value() + " : " + ex.getMessage(), ex);
        } catch (WebClientRequestException ex) {
            log.error("[{}] STEP 3/4 — Ollama connection failed after {} ms: {}",
                    requestId, System.currentTimeMillis() - start, ex.getMessage());
            throw new AiSummaryException(buildUnreachableMessage(), ex);
        } catch (Exception ex) {
            if (isTimeout(ex)) {
                log.error("[{}] STEP 3/4 — Ollama TIMEOUT after {} ms (limit {}s). "
                                + "Réduisez le PDF ou utilisez un modèle plus léger.",
                        requestId, System.currentTimeMillis() - start, properties.getReadTimeoutSeconds());
                throw new AiSummaryException(
                        "Délai Ollama dépassé (" + properties.getReadTimeoutSeconds()
                                + " s). Essayez un PDF plus court ou vérifiez que le modèle « "
                                + properties.getModel() + " » est bien installé (ollama list).",
                        ex);
            }
            log.error("[{}] STEP 3/4 — Ollama unexpected error after {} ms",
                    requestId, System.currentTimeMillis() - start, ex);
            throw new AiSummaryException("Erreur Ollama : " + ex.getMessage(), ex);
        }
    }

    private String truncateOutline(String outline) {
        int max = properties.getMaxHeadingsOutlineChars();
        if (outline.length() <= max) {
            return outline;
        }
        return outline.substring(0, max) + "\n\n[… structure tronquée …]";
    }

    private String buildUnreachableMessage() {
        return "Impossible de joindre Ollama à " + properties.getOllamaBaseUrl()
                + ". Vérifiez : 1) `ollama serve` actif, 2) modèle `ollama pull "
                + properties.getModel() + "`, 3) en Docker utilisez host.docker.internal:11434 "
                + "et OLLAMA_HOST=0.0.0.0 sur la machine hôte.";
    }

    private static boolean isTimeout(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            String name = current.getClass().getSimpleName();
            if (name.contains("Timeout") || name.contains("timeout")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
