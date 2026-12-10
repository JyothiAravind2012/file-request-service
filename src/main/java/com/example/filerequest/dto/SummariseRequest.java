package com.example.filerequest.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
/**
 * text  - one letter (or draft text) to summarise.
 * texts - several letters, for multi-document tasks such as multi-tender-summary.
 * notes - optional reviewer notes with suggestions for the summary. They guide the rewrite and are never copied in as text.
 * Give text, texts, or both. department and advertisementType are optional context.
 */
public record SummariseRequest(
        @Size(max = 100_000) String text,
        @Size(max = 20) List<@NotBlank @Size(max = 100_000) String> texts,
        @Size(max = 20) List<@NotBlank @Size(max = 4000) String> notes,
        @Size(max = 250) String department,
        @Size(max = 250) String advertisementType) {
}
