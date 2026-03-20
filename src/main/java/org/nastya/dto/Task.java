package org.nastya.dto;

import lombok.Builder;
import lombok.Data;
import org.nastya.enums.TaskStatus;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Data
@Builder
public class Task {
    UUID taskId;
    TaskStatus status;
    int durationSeconds;
    Instant createdAt;
    Instant startedAt;
    Instant finishedAt;
    CompletableFuture<Task> future;
}
