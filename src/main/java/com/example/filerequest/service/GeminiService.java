package com.example.filerequest.service;
import com.example.filerequest.config.GeminiProperties;
import com.example.filerequest.dto.ChatMessage;
import com.example.filerequest.dto.ChatRequest;
import com.example.filerequest.dto.ChatResponse;
import com.example.filerequest.exception.ClaudeApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
@Service
public class GeminiService {
    private final GeminiProperties props;
    private final RestClient client;
    public GeminiService(GeminiProperties props) {
        this.props = props;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(60_000);
        this.client = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(props.apiUrl())
                .defaultHeader("x-goog-api-key", props.apiKey() == null ? "" : props.apiKey())
                .build();
    }
    public boolean isConfigured() {
        return props.apiKey() != null && !props.apiKey().isBlank();
    }
    public ChatResponse chat(ChatRequest request) {
        return chat(request, props.systemPrompt());
    }

    /** Same as chat(request), with the given system prompt instead of the configured default. */
    public ChatResponse chat(ChatRequest request, String systemPrompt) {
        if (!isConfigured()) {
            throw new ClaudeApiException("Gemini API key is not configured (set GEMINI_API_KEY)");
        }
        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.history() != null) {
            for (ChatMessage m : request.history()) {
                String role = "assistant".equals(m.role()) ? "model" : "user";
                contents.add(Map.of("role", role, "parts", List.of(Map.of("text", m.content()))));
            }
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", request.message()))));
        Map<String, Object> body = new LinkedHashMap<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            body.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));
        }
        body.put("contents", contents);
        body.put("generationConfig", Map.of("maxOutputTokens", props.maxTokens()));
        try {
            JsonNode response = client.post()
                    .uri("/{model}:generateContent", props.model())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            return new ChatResponse(extractText(response));
        } catch (RestClientResponseException e) {
            throw new ClaudeApiException("Gemini returned HTTP " + e.getStatusCode().value()
                    + ": " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new ClaudeApiException("Could not reach Gemini: " + e.getMessage(), e);
        }
    }
    private String extractText(JsonNode response) {
        StringBuilder sb = new StringBuilder();
        if (response != null) {
            for (JsonNode part : response.path("candidates").path(0).path("content").path("parts")) {
                sb.append(part.path("text").asText(""));
            }
        }
        if (sb.length() == 0) {
            throw new ClaudeApiException("Gemini returned an empty response");
        }
        return sb.toString();
    }
}
