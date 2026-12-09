package com.example.filerequest.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix = "gemini")
public record GeminiProperties(String apiKey, String apiUrl, String model, Integer maxTokens, String systemPrompt) {
    public GeminiProperties {
        apiUrl = apiUrl == null || apiUrl.isBlank() ? "https://generativelanguage.googleapis.com/v1beta/models" : apiUrl;
        model = model == null || model.isBlank() ? "gemini-1.5-flash" : model;
        maxTokens = maxTokens == null ? 1024 : maxTokens;
    }
}
