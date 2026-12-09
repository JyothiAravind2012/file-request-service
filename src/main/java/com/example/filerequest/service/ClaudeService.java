package com.example.filerequest.service;

import com.example.filerequest.config.ClaudeProperties;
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
public class ClaudeService {

    private final ClaudeProperties props;
    private final RestClient client;

    public ClaudeService(ClaudeProperties props) {
        this.props = props;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(60_000);
        this.client = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(props.apiUrl())
                .defaultHeader("anthropic-version", "2023-06-01")
                .defaultHeader("x-api-key", props.apiKey() == null ? "" : props.apiKey())
                .build();
    }

    public ChatResponse chat(ChatRequest request) {
        return chat(request, props.systemPrompt());
    }

    /** Same as chat(request), with the given system prompt instead of the configured default. */
    public ChatResponse chat(ChatRequest request, String systemPrompt) {
        if (props.apiKey() == null || props.apiKey().isBlank()) {
            throw new ClaudeApiException("Claude API key is not configured (set ANTHROPIC_API_KEY)");
        }

        List<Map<String, String>> messages = new ArrayList<>();
        if (request.history() != null) {
            for (ChatMessage m : request.history()) {
                messages.add(Map.of("role", m.role(), "content", m.content()));
            }
        }
        messages.add(Map.of("role", "user", "content", request.message()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.model());
        body.put("max_tokens", props.maxTokens());
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            body.put("system", systemPrompt);
        }
        body.put("messages", messages);

        try {
            JsonNode response = client.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            return new ChatResponse(extractText(response));
        } catch (RestClientResponseException e) {
            throw new ClaudeApiException("Claude returned HTTP " + e.getStatusCode().value()
                    + ": " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new ClaudeApiException("Could not reach Claude: " + e.getMessage(), e);
        }
    }

    private String extractText(JsonNode response) {
        StringBuilder sb = new StringBuilder();
        if (response != null && response.has("content")) {
            for (JsonNode block : response.get("content")) {
                if ("text".equals(block.path("type").asText())) {
                    sb.append(block.path("text").asText());
                }
            }
        }
        if (sb.length() == 0) {
            throw new ClaudeApiException("Claude returned an empty response");
        }
        return sb.toString();
    }
}
