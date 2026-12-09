package com.example.filerequest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** One earlier turn of the conversation. role is "user" or "assistant". */
public record ChatMessage(
        @Pattern(regexp = "user|assistant", message = "role must be user or assistant") String role,
        @NotBlank String content) {
}
