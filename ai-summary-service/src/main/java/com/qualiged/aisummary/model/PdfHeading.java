package com.qualiged.aisummary.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PdfHeading {

    int level;
    String text;
    int page;
    /** OUTLINE = signet PDF ; FONT = détection taille de police */
    String source;
}
