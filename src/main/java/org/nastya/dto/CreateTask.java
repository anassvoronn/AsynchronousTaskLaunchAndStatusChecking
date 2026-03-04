package org.nastya.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateTask(@NotNull @Min(1) Integer durationSeconds) {
}
