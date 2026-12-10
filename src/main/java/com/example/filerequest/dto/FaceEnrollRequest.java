package com.example.filerequest.dto;
import jakarta.validation.constraints.NotNull;
import java.util.List;
/** Five face-api descriptors, each with 128 numbers. */
public record FaceEnrollRequest(@NotNull List<List<Double>> descriptors) {
}
