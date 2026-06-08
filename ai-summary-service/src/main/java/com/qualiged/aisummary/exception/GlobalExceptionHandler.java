package com.qualiged.aisummary.exception;

import com.qualiged.aisummary.api.dto.SummaryErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<SummaryErrorResponse> handleValidation(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new SummaryErrorResponse(false, ex.getMessage(), "VALIDATION_ERROR"));
    }

    @ExceptionHandler(AiSummaryException.class)
    public ResponseEntity<SummaryErrorResponse> handleAiSummary(AiSummaryException ex) {
        log.error("AI summary error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new SummaryErrorResponse(false, ex.getMessage(), "AI_SUMMARY_ERROR"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<SummaryErrorResponse> handleMaxUpload(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new SummaryErrorResponse(false, "Fichier PDF trop volumineux.", "PAYLOAD_TOO_LARGE"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<SummaryErrorResponse> handleGeneric(Exception ex) {
        log.error("Unexpected AI summary error", ex);
        String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new SummaryErrorResponse(false, "Erreur interne : " + detail, "INTERNAL_ERROR"));
    }
}
