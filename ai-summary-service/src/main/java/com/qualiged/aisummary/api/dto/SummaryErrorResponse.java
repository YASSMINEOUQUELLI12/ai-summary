package com.qualiged.aisummary.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SummaryErrorResponse {

    private boolean success;
    private String message;
    private String code;
}
