package org.nastya.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.nastya.dto.Task;
import org.nastya.enums.TaskStatus;
import org.nastya.repository.TaskRegistry;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {
    private final ThreadPoolExecutor threadPoolExecutor;
    private final TaskRegistry taskRegistry;

    public UUID createTask(Integer durationSeconds) {

        UUID taskId = UUID.randomUUID();

        log.info("Creating new task: id={}, duration={} seconds", taskId, durationSeconds);

        Task task = buildTask(taskId, durationSeconds);

        CompletableFuture<Task> future = startAsyncTask(task);
        task.setFuture(future);

        taskRegistry.save(task);

        return taskId;
    }

    public Task getTask(UUID taskId) {
        log.debug("Fetching task: id={}", taskId);
        Task task = taskRegistry.get(taskId);

        if (task == null) {
            log.warn("Task not found: id={}", taskId);
        }
        return task;
    }

    public List<Task> getAllTasks() {
        log.debug("Fetching all tasks. Total count={}", taskRegistry.size());
        return taskRegistry.getAll();
    }

    public void cancelAllTasks() {
        log.warn("Cancelling all running tasks...");
        int cancelledCount = 0;

        threadPoolExecutor.getQueue().clear();

        for (Task task : taskRegistry.getAll()) {
            CompletableFuture<Task> future = task.getFuture();
            if (future != null && !future.isDone()) {
                boolean cancelled = future.cancel(true);
                if (cancelled) {
                    task.getStatus().set(TaskStatus.CANCELLED);
                    task.setFinishedAt(Instant.now());
                    cancelledCount++;
                }
            }
        }
        log.info("All tasks cancellation completed. Cancelled count={}", cancelledCount);
    }

    public void deleteAllTasks() {
        log.warn("Deleting all tasks from registry...");
        cancelAllTasks();
        int totalBeforeClear = taskRegistry.size();
        taskRegistry.clear();
        log.info("Task registry cleared. Removed={}", totalBeforeClear);
    }

    private Task buildTask(UUID taskId, Integer durationSeconds) {
        return Task.builder()
                .taskId(taskId)
                .status(new AtomicReference<>(TaskStatus.PENDING))
                .durationSeconds(durationSeconds)
                .createdAt(Instant.now())
                .build();
    }

    private CompletableFuture<Task> startAsyncTask(Task task) {
        return CompletableFuture
                .supplyAsync(() -> runTask(task), threadPoolExecutor)
                .orTimeout(30, TimeUnit.SECONDS)
                .whenComplete((t, ex) -> {
                    if (ex instanceof TimeoutException) {
                        Thread.currentThread().interrupt();
                    }
                    completeTask(task, ex);
                });
    }

    private Task runTask(Task task) {
        log.info("Task started: id={}, thread={}",
                task.getTaskId(),
                Thread.currentThread().getName());

        task.getStatus().set(TaskStatus.RUNNING);
        task.setStartedAt(Instant.now());

        try {
            executeTask(task.getDurationSeconds());
            return task;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("InterruptedException caught!");
            throw new RuntimeException("Task interrupted", e);
        }
    }

    private void completeTask(Task task, Throwable ex) {
        task.setFinishedAt(Instant.now());
        if (ex == null) {
            task.getStatus().set(TaskStatus.SUCCESS);
            log.info("Task completed successfully: id={}", task.getTaskId());
            return;
        }

        Throwable cause = ex instanceof CompletionException
                ? ex.getCause()
                : ex;

        if (cause instanceof CancellationException) {
            task.getStatus().set(TaskStatus.CANCELLED);

            log.warn("Task cancelled: id={}", task.getTaskId());

        } else if (cause instanceof TimeoutException) {
            task.getStatus().set(TaskStatus.FAILED);
            log.error("Task timeout: id={}", task.getTaskId());

        } else {
            task.getStatus().set(TaskStatus.FAILED);

            log.error("Task failed: id={}, error={}",
                    task.getTaskId(),
                    ex.getMessage(),
                    ex);
        }
    }

    private void executeTask(Integer durationSeconds) throws InterruptedException {
        log.debug("Executing task logic: duration={} seconds, thread={}",
                durationSeconds,
                Thread.currentThread().getName());

        Thread.sleep(durationSeconds * 1000L);
    }

}