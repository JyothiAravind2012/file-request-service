package com.example.filerequest.document;
import com.example.filerequest.document.DocumentDto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final DocumentService service;
    public DocumentController(DocumentService service) { this.service = service; }
    /** Store text parsed from an attached file as embedded chunks. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IngestResponse ingest(@Valid @RequestBody IngestRequest req) { return service.ingest(req); }
    /** Semantic search over stored chunks. */
    @PostMapping("/search")
    public SearchResponse search(@Valid @RequestBody SearchRequest req) { return service.search(req); }
}
