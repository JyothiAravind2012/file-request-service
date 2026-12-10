package com.example.filerequest.controller;
import com.example.filerequest.dto.SummariseRequest;
import com.example.filerequest.dto.TranslateRequest;
import com.example.filerequest.dto.TranslateResponse;
import com.example.filerequest.dto.SummariseResponse;
import com.example.filerequest.service.AiInstructions;
import com.example.filerequest.service.AssistService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/assist")
public class AssistController {
    private final AssistService service;
    private final AiInstructions instructions;
    public AssistController(AssistService service, AiInstructions instructions) {
        this.service = service;
        this.instructions = instructions;
    }
    /**
     * Turns letter text into advertisement copy following the rules of `task` in ai-instructions.yml
     * (e.g. tender-summary, diary-summary). 400 for an unknown task, 502 when the AI backend fails.
     */
    @PostMapping("/summarise")
    public SummariseResponse summarise(@RequestParam(required = false) String task,
                                       @Valid @RequestBody SummariseRequest request) {
        return service.summarise(task, request);
    }
    /** Translates a short text (e.g. an assistant message) into `target` (en or ml). 502 when the AI backend fails. */
    @PostMapping("/translate")
    public TranslateResponse translate(@Valid @RequestBody TranslateRequest request) {
        return service.translate(request);
    }
        /** Available task names and what each is for. */
    @GetMapping("/tasks")
    public Map<String, String> tasks() {
        return instructions.descriptions();
    }
}
