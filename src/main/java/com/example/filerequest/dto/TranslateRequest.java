package com.example.filerequest.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
/** target: "en" (English) or "ml" (Malayalam). */
public record TranslateRequest(
        @NotBlank @Size(max = 8000) String text,
        @NotBlank @Pattern(regexp = "en|ml", message = "must be en or ml") String target) {
}
