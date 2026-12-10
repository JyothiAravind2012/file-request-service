package com.example.filerequest.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
/** Face login settings (app.face.*). Distances are Euclidean, as computed by face-api and pgvector's {@code <->}. */
@ConfigurationProperties(prefix = "app.face")
public record FaceProperties(Boolean enabled, Double maxDistance, Double minMargin, Double enrollDuplicateDistance,
                             Long preAuthTtlSeconds, Integer maxFailures, Long lockoutMinutes,
                             Integer rateLimitPerMinute, Integer candidateLimit, String tokenSecret) {
    public FaceProperties {
        enabled = enabled != null && enabled;
        maxDistance = maxDistance == null ? 0.45 : maxDistance;
        minMargin = minMargin == null ? 0.07 : minMargin;
        enrollDuplicateDistance = enrollDuplicateDistance == null ? 0.35 : enrollDuplicateDistance;
        preAuthTtlSeconds = preAuthTtlSeconds == null ? 120L : preAuthTtlSeconds;
        maxFailures = maxFailures == null ? 5 : maxFailures;
        lockoutMinutes = lockoutMinutes == null ? 15L : lockoutMinutes;
        rateLimitPerMinute = rateLimitPerMinute == null ? 10 : rateLimitPerMinute;
        candidateLimit = candidateLimit == null ? 10 : candidateLimit;
        tokenSecret = tokenSecret == null ? "" : tokenSecret;
    }
}
