package com.example.filerequest.controller;

import com.example.filerequest.dto.ChatRequest;
import com.example.filerequest.dto.ChatResponse;
import com.example.filerequest.service.ClaudeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ClaudeService claudeService;

    public ChatController(ClaudeService claudeService) {
        this.claudeService = claudeService;
    }

    /** Sends the user's text (and optional history) to Claude and returns the reply. */
    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return claudeService.chat(request);
    }
}
