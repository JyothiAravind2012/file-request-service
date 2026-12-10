package com.example.filerequest.dto;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
/** Used for both request and response. id, updatedBy and the timestamps are set by the server. */
public record AiInstructionSetDto(
        Long id,
        @NotBlank @Size(max = 100)
        @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "use lowercase letters, digits and single hyphens, e.g. tender-summary")
        String taskKey,
        @NotBlank @Size(max = 250) String title,
        @Size(max = 500) String description,
        @Size(max = 4000) String role,
        @NotNull @Size(max = 100) List<@NotBlank @Size(max = 1000) String> rules,
        @Min(500) @Max(100_000) Integer maxInputChars,
        String updatedBy,
        Instant createdAt,
        Instant updatedAt
) {
}
