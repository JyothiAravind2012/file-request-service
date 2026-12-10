package com.example.filerequest.controller;
import com.example.filerequest.config.AuthInterceptor;
import com.example.filerequest.dto.AiInstructionSetDto;
import com.example.filerequest.service.AiInstructionSetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/ai-instructions")
public class AiInstructionSetController {
    private final AiInstructionSetService service;
    public AiInstructionSetController(AiInstructionSetService service) {
        this.service = service;
    }
    @GetMapping
    public List<AiInstructionSetDto> list() {
        return service.list();
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AiInstructionSetDto create(@Valid @RequestBody AiInstructionSetDto dto, HttpServletRequest req) {
        return service.create(dto, user(req));
    }
    @PutMapping("/{id}")
    public AiInstructionSetDto update(@PathVariable Long id, @Valid @RequestBody AiInstructionSetDto dto, HttpServletRequest req) {
        return service.update(id, dto, user(req));
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
    private static String user(HttpServletRequest req) {
        Object u = req.getAttribute(AuthInterceptor.USER_ATTRIBUTE);
        return u == null ? null : u.toString();
    }
}
