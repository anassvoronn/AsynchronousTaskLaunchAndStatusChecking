package org.nastya.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.nastya.dto.Task;
import org.nastya.enums.TaskStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {
    private final ExecutorService executorService;
    private final Map<String, CompletableFuture<Task>> tasks = new ConcurrentHashMap<>();

    public UUID createTask(Integer durationSeconds) {
        UUID taskId = UUID.randomUUID();
        Task task = Task.builder()
                .taskId(taskId)
                .status(TaskStatus.PENDING)
                .durationSeconds(durationSeconds)
                .createdAt(Instant.now())
                .build();
        CompletableFuture<Task> future =
                CompletableFuture.supplyAsync(() -> executeTask(task), executorService);
        tasks.put(taskId.toString(), future);
        return taskId;
    }

    private Task executeTask(Task task) {
        try {
            log.info("Задача {} выполняется в потоке {}",
                    task.getTaskId(),
                    Thread.currentThread().getName());

            task.setStatus(TaskStatus.RUNNING);
            task.setStartedAt(Instant.now());

            Thread.sleep(task.getDurationSeconds() * 1000L);

            task.setStatus(TaskStatus.SUCCESS);
            task.setFinishedAt(Instant.now());
            task.setResult("Completed in " + task.getDurationSeconds() + " seconds");

        } catch (Exception e) {
            task.setStatus(TaskStatus.FAILED);
            task.setFinishedAt(Instant.now());
            task.setError(e.getMessage());
            log.error("Ошибка при выполнении задачи {}: {}", task.getTaskId(), e.getMessage(), e);
        }
        return task;
    }

    public Task getTask(String taskId) {
        CompletableFuture<Task> future = tasks.get(taskId);

        return mapFutureToTask(taskId, future);
    }

    public List<Task> getAllTasks() {
        return tasks.entrySet()
                .stream()
                .map(entry -> mapFutureToTask(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Task mapFutureToTask(String taskId, CompletableFuture<Task> future) {
        if (!future.isDone()) {
            return Task.builder()
                    .taskId(UUID.fromString(taskId))
                    .createdAt(Instant.now())
                    .startedAt(Instant.now())
                    .finishedAt(Instant.now())
                    .status(TaskStatus.RUNNING)
                    .build();
        }

        if (future.isCompletedExceptionally()) {
            return Task.builder()
                    .taskId(UUID.fromString(taskId))
                    .createdAt(Instant.now())
                    .startedAt(Instant.now())
                    .finishedAt(Instant.now())
                    .status(TaskStatus.FAILED)
                    .build();
        }

        return future.getNow(null);
    }
}