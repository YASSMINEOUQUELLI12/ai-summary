package com.qualiged.aisummary.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OllamaGenerateRequest {

    private String model;
    private String prompt;

    @JsonProperty("stream")
    private boolean stream = false;

    private OllamaOptions options;
}
