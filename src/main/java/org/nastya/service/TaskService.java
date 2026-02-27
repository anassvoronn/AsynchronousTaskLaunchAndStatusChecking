package org.nastya.service;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.nastya.dto.Task;
import org.nastya.enums.TaskStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final ExecutorService executorService;
    private final Map<String, Task> tasks = new ConcurrentHashMap<>();

    public String createTask(Integer durationSeconds) {
        if (durationSeconds == null || durationSeconds <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "durationSeconds must be greater than 0");
        }
        String taskId = UUID.randomUUID().toString();
        Task task = Task.builder()
                .taskId(UUID.fromString(taskId))
                .status(TaskStatus.PENDING)
                .durationSeconds(durationSeconds)
                .createdAt(Instant.now())
                .build();
        tasks.put(taskId, task);
        executorService.submit(() -> executeTask(taskId));
        return taskId;
    }

    private void executeTask(String taskId) {
        Task task = tasks.get(taskId);
        try {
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
        }
    }

    public Task getTask(String taskId) {
        Task task = tasks.get(taskId);
        if (task == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Task with id " + taskId + " not found"
            );
        }
        return task;
    }

    @PreDestroy
    public void shutdown() {
        executorService.shutdown();
    }
}
