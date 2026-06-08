package com.qualiged.aisummary.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OllamaOptions {

    /** Limite de tokens générés (résumé court = plus rapide). */
    @JsonProperty("num_predict")
    private Integer numPredict;

    /** Fenêtre de contexte (plus petit = plus rapide sur CPU). */
    @JsonProperty("num_ctx")
    private Integer numCtx;

    private Double temperature;
}
