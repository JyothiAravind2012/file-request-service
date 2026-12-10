package com.example.filerequest.controller;

import com.example.filerequest.dto.FileRequestDto;
import com.example.filerequest.service.FileRequestService;
import com.example.filerequest.config.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/file-requests")
public class FileRequestController {

    private final FileRequestService service;

    public FileRequestController(FileRequestService service) {
        this.service = service;
    }

    /** Save a new file request. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FileRequestDto create(@Valid @RequestBody FileRequestDto dto, HttpServletRequest req) {
        Object user = req.getAttribute(AuthInterceptor.USER_ATTRIBUTE);
        return service.create(dto, user == null ? null : user.toString());
    }

    /** Save changes to an existing file request (e.g. Draft -> Submitted). */
    @PutMapping("/{id}")
    public FileRequestDto update(@PathVariable Long id, @Valid @RequestBody FileRequestDto dto) {
        return service.update(id, dto);
    }

    /** Get one file request for display in the UI. */
    @GetMapping("/{id}")
    public FileRequestDto get(@PathVariable Long id) {
        return service.get(id);
    }

    /** List of file requests with status = Draft. */
    @GetMapping("/drafts")
    public List<FileRequestDto> drafts() {
        return service.listDrafts();
    }

    /** List of file requests with status = Submitted. */
    @GetMapping("/submitted")
    public List<FileRequestDto> submitted() {
        return service.listSubmitted();
    }
}
