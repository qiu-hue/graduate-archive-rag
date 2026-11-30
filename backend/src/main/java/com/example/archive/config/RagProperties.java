package com.example.archive.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "rag")
public class RagProperties {
    private boolean enabled = true;
    private String baseUrl = "http://127.0.0.1:8001";
    private int timeoutSeconds = 15;
    private int topK = 6;
    private double minConfidence = 0.35;
}
