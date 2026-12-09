package com.example.filerequest.dto;

public record LoginResponse(boolean success, String username, String token) {
}
