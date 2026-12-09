package com.example.filerequest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * message - the new text typed by the user.
 * history - optional earlier turns (oldest first), so the bot can handle follow-up questions.
 */
public record ChatRequest(
        @NotBlank @Size(max = 10000) String message,
        @Valid @Size(max = 40) List<ChatMessage> history) {
}
