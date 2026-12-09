package com.example.filerequest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "claude")
public record ClaudeProperties(String apiKey, String apiUrl, String model, Integer maxTokens, String systemPrompt) {

    public ClaudeProperties {
        apiUrl = apiUrl == null || apiUrl.isBlank() ? "https://api.anthropic.com/v1/messages" : apiUrl;
        maxTokens = maxTokens == null ? 1024 : maxTokens;
    }
}
