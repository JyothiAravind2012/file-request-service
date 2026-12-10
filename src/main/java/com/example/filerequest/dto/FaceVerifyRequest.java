package com.example.filerequest.dto;
import jakarta.validation.constraints.NotBlank;
public record FaceVerifyRequest(@NotBlank String preAuthToken, @NotBlank String passphrase) {
}
