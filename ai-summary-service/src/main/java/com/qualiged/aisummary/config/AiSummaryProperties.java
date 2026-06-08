package com.qualiged.aisummary.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "ai-summary")
public class AiSummaryProperties {

    private String ollamaBaseUrl = "http://localhost:11434";
    /** Modèle léger recommandé : llama3.2:1b ou llama3.2:3b */
    private String model = "llama3.2:1b";
    /** Nombre max de pages PDF analysées pour la structure. */
    private int maxPdfPages = 12;
    /** Nombre max de titres / intertitres envoyés à l'IA. */
    private int maxHeadings = 60;
    /** Longueur max d'une ligne de titre. */
    private int maxHeadingLineChars = 160;
    /** Outline Markdown max envoyé à Ollama (titres uniquement). */
    private int maxHeadingsOutlineChars = 4_000;
    private int numPredict = 320;
    private int numCtx = 4096;
    private double temperature = 0.3;
    private int connectTimeoutSeconds = 10;
    /** Délai max pour l'inférence Ollama (CPU : 60–180 s selon machine). */
    private int readTimeoutSeconds = 180;
    /** Ping rapide avant generate (évite d'attendre 3 min si Ollama est down). */
    private int ollamaPingTimeoutSeconds = 8;
}
