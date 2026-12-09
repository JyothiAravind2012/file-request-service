package com.example.filerequest.service;
import com.example.filerequest.config.ChatProperties;
import com.example.filerequest.dto.ChatRequest;
import com.example.filerequest.dto.ChatResponse;
import com.example.filerequest.exception.ClaudeApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.function.BiFunction;
/** Routes chat to the configured primary backend and optionally falls back to the other. */
@Service
public class ChatService {
    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private final ClaudeService claude;
    private final GeminiService gemini;
    private final ChatProperties props;
    public ChatService(ClaudeService claude, GeminiService gemini, ChatProperties props) {
        this.claude = claude;
        this.gemini = gemini;
        this.props = props;
    }
    /** Uses each backend's configured default system prompt. */
    public ChatResponse chat(ChatRequest request) {
        return chat(request, null);
    }

    /** systemPrompt null = the backend's configured default. */
    public ChatResponse chat(ChatRequest request, String systemPrompt) {
        boolean geminiPrimary = "gemini".equals(props.provider());
        BiFunction<ChatRequest, String, ChatResponse> claudeCall =
                (r, sp) -> sp == null ? claude.chat(r) : claude.chat(r, sp);
        BiFunction<ChatRequest, String, ChatResponse> geminiCall =
                (r, sp) -> sp == null ? gemini.chat(r) : gemini.chat(r, sp);
        BiFunction<ChatRequest, String, ChatResponse> primary = geminiPrimary ? geminiCall : claudeCall;
        BiFunction<ChatRequest, String, ChatResponse> secondary = geminiPrimary ? claudeCall : geminiCall;
        String primaryName = geminiPrimary ? "Gemini" : "Claude";
        try {
            return primary.apply(request, systemPrompt);
        } catch (ClaudeApiException e) {
            if (!props.fallbackEnabled()) {
                throw e;
            }
            log.warn("{} failed ({}), falling back to the other provider", primaryName, e.getMessage());
            try {
                return secondary.apply(request, systemPrompt);
            } catch (ClaudeApiException e2) {
                throw new ClaudeApiException(primaryName + " failed: " + e.getMessage()
                        + " | fallback failed: " + e2.getMessage(), e2);
            }
        }
    }
}
