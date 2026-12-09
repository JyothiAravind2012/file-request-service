package com.example.filerequest.controller;
import com.example.filerequest.dto.NoteDto;
import com.example.filerequest.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/file-requests/{fileRequestId}/notes")
public class NoteController {
    private final NoteService service;
    public NoteController(NoteService service) {
        this.service = service;
    }
    /** Notes on a file request, oldest first. */
    @GetMapping
    public List<NoteDto> list(@PathVariable Long fileRequestId) {
        return service.list(fileRequestId);
    }
    /** Add a note to a file request. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDto add(@PathVariable Long fileRequestId, @Valid @RequestBody NoteDto dto) {
        return service.add(fileRequestId, dto);
    }
}
