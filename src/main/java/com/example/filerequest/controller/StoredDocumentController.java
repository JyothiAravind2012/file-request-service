package com.example.filerequest.controller;
import com.example.filerequest.dto.FileRequestDto;
import com.example.filerequest.service.StoredDocumentService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
@RestController
@RequestMapping("/api/file-requests/{id}/document")
public class StoredDocumentController {
    private final StoredDocumentService service;
    public StoredDocumentController(StoredDocumentService service) {
        this.service = service;
    }
    /** Upload (or replace) the document of a file request. Form field name: file. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileRequestDto upload(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return service.store(id, file);
    }
    /** Download the document, or show it in the browser when the type is safe to display. */
    @GetMapping
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        StoredDocumentService.Document doc = service.load(id);
        ContentDisposition disposition = (doc.inline() ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(doc.name(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "sandbox")
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .body(doc.resource());
    }
}
