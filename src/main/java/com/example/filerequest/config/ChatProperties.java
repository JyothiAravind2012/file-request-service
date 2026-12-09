package com.example.filerequest.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
/**
 * provider: "claude" or "gemini" selects the primary backend.
 * fallbackEnabled: when the primary fails, try the other one.
 */
@ConfigurationProperties(prefix = "chat")
public record ChatProperties(String provider, Boolean fallbackEnabled) {
    public ChatProperties {
        provider = provider == null || provider.isBlank() ? "claude" : provider.trim().toLowerCase();
        fallbackEnabled = fallbackEnabled == null || fallbackEnabled;
    }
}
