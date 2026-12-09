package com.example.filerequest.controller;

import com.example.filerequest.dto.ChatRequest;
import com.example.filerequest.dto.ChatResponse;
import com.example.filerequest.service.AiInstructions;
import com.example.filerequest.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final AiInstructions instructions;

    public ChatController(ChatService chatService, AiInstructions instructions) {
        this.chatService = chatService;
        this.instructions = instructions;
    }

    /** Sends the user's text (and optional history) to the configured AI backend, following the rules of `task` in ai-instructions.yml. */
    @PostMapping
    public ChatResponse chat(@RequestParam(defaultValue = "chat") String task,
                             @Valid @RequestBody ChatRequest request) {
        return chatService.chat(request, instructions.systemPrompt(task));
    }
}
