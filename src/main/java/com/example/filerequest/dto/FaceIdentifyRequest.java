package com.example.filerequest.dto;
import jakarta.validation.constraints.NotNull;
import java.util.List;
public record FaceIdentifyRequest(@NotNull List<Double> descriptor) {
}
