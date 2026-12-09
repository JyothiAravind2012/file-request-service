package com.example.filerequest.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
/** Used for both request and response. id, fileRequestId and createdAt are set by the server. */
public record NoteDto(
        Long id,
        Long fileRequestId,
        @NotBlank @Size(max = 4000) String content,
        @NotBlank @Size(max = 250) String authorName,
        @Size(max = 250) String authorDesignation,
        Instant createdAt
) {
}
