package com.qualiged.aisummary.api;

import com.qualiged.aisummary.api.dto.SummaryErrorResponse;
import com.qualiged.aisummary.api.dto.SummaryResponse;
import com.qualiged.aisummary.config.AiSummaryProperties;
import com.qualiged.aisummary.exception.AiSummaryException;
import com.qualiged.aisummary.service.AiSummaryService;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/ai-summary")
public class AiSummaryController {

    private final AiSummaryService aiSummaryService;
    private final AiSummaryProperties properties;
    private final Executor aiSummaryExecutor;

    public AiSummaryController(
            AiSummaryService aiSummaryService,
            AiSummaryProperties properties,
            @Qualifier("aiSummaryExecutor") Executor aiSummaryExecutor) {
        this.aiSummaryService = aiSummaryService;
        this.properties = properties;
        this.aiSummaryExecutor = aiSummaryExecutor;
    }

    /**
     * Traitement asynchrone : libère le thread Tomcat pendant l'appel Ollama (souvent 1–3 min sur CPU).
     */
    @PostMapping(value = "/summarize", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DeferredResult<ResponseEntity<?>> summarize(@RequestParam("file") MultipartFile file) {
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        long servletTimeoutMs = Duration.ofSeconds(properties.getReadTimeoutSeconds() + 90L).toMillis();
        DeferredResult<ResponseEntity<?>> deferredResult = new DeferredResult<>(servletTimeoutMs);

        log.info("[{}] HTTP POST /ai-summary/summarize received — file={}, size={}, servletTimeoutMs={}",
                requestId, file.getOriginalFilename(), file.getSize(), servletTimeoutMs);

        deferredResult.onTimeout(() -> {
            log.error("[{}] Servlet DeferredResult TIMEOUT after {} ms — client/proxy may have disconnected",
                    requestId, servletTimeoutMs);
            deferredResult.setResult(ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                    .body(new SummaryErrorResponse(false,
                            "Délai dépassé côté serveur (" + (servletTimeoutMs / 1000) + " s). "
                                    + "Réessayez avec un PDF plus court.",
                            "GATEWAY_TIMEOUT")));
        });

        final byte[] pdfBytes;
        final String filename;
        try {
            pdfBytes = file.getBytes();
            filename = file.getOriginalFilename();
        } catch (IOException ex) {
            log.error("[{}] Failed to read uploaded multipart file", requestId, ex);
            deferredResult.setResult(ResponseEntity.badRequest()
                    .body(new SummaryErrorResponse(false, "Lecture du fichier uploadé impossible.", "UPLOAD_READ_ERROR")));
            return deferredResult;
        }

        CompletableFuture
                .supplyAsync(() -> aiSummaryService.summarizePdf(requestId, pdfBytes, filename), aiSummaryExecutor)
                .whenComplete((response, error) -> {
                    if (error != null) {
                        Throwable root = unwrap(error);
                        log.error("[{}] Pipeline failed: {}", requestId, root.getMessage(), root);
                        if (root instanceof IllegalArgumentException illegal) {
                            deferredResult.setResult(ResponseEntity.badRequest()
                                    .body(new SummaryErrorResponse(false, illegal.getMessage(), "VALIDATION_ERROR")));
                        } else if (root instanceof AiSummaryException ai) {
                            deferredResult.setResult(ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                                    .body(new SummaryErrorResponse(false, ai.getMessage(), "AI_SUMMARY_ERROR")));
                        } else {
                            deferredResult.setResult(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                    .body(new SummaryErrorResponse(false,
                                            "Erreur interne : " + root.getMessage(), "INTERNAL_ERROR")));
                        }
                        return;
                    }
                    log.info("[{}] HTTP response 200 OK — returning summary to client", requestId);
                    deferredResult.setResult(ResponseEntity.ok(response));
                });

        return deferredResult;
    }

    private static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }
}
