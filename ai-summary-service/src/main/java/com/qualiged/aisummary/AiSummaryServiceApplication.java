package com.qualiged.aisummary;

import com.qualiged.aisummary.config.AiSummaryProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AiSummaryProperties.class)
public class AiSummaryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiSummaryServiceApplication.class, args);
    }
}
