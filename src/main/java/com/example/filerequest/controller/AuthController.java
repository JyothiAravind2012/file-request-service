package com.example.filerequest.controller;

import com.example.filerequest.dto.LoginRequest;
import com.example.filerequest.dto.LoginResponse;
import com.example.filerequest.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public endpoint. Returns a token that must be sent as "Authorization: Bearer <token>". */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    public void logout(@RequestHeader("Authorization") String authorization) {
        authService.logout(authorization.replaceFirst("(?i)^Bearer\\s+", "").trim());
    }
}
