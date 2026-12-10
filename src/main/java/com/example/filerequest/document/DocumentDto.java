package com.example.filerequest.document;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
public final class DocumentDto {
    private DocumentDto() {}
    /** Text parsed in the browser (pdf.js) for one attached file. */
    public record IngestRequest(
            @NotBlank @Size(max = 500) String fileName,
            Long fileRequestId,
            @NotBlank @Size(max = 5_000_000) String text) {}
    /** The saved request that already holds a document with the same text. */
    public record ExistingRequest(Long requestId, String referenceNumber, String status, String subject,
                                  String createdBy, String assignee) {}
    /** existingRequest is set only for a duplicate whose document already belongs to a saved request. */
    public record IngestResponse(Long documentId, int chunks, boolean embedded, boolean duplicate,
                                 ExistingRequest existingRequest) {}
    public record SearchRequest(@NotBlank @Size(max = 2000) String query, Integer limit) {}
    public record SearchHit(Long documentId, String fileName, Long fileRequestId, int chunkIndex,
                            String content, double score) {}
    public record SearchResponse(List<SearchHit> hits) {}
}
