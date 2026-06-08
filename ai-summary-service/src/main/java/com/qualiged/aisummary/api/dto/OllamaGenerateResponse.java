package com.qualiged.aisummary.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OllamaGenerateResponse {

    private String response;
    private boolean done;
    private String error;
}
