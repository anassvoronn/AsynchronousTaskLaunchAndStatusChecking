package org.nastya.controller;

import lombok.RequiredArgsConstructor;
import org.nastya.dto.CreateTask;
import org.nastya.dto.CreatedTask;
import org.nastya.dto.Task;
import jakarta.validation.Valid;
import org.nastya.service.TaskService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @PostMapping
    public CreatedTask createTask(@Valid @RequestBody CreateTask request) {
        UUID taskId = taskService.createTask(request.durationSeconds());
        return new CreatedTask(taskId);
    }

    @GetMapping("/{taskId}")
    public Task getTask(@PathVariable UUID taskId) {
        return taskService.getTask(taskId);
    }

    @GetMapping
    public List<Task> getAllTasks() {
        return taskService.getAllTasks();
    }

    @PostMapping("/cancel")
    public void cancelAll() {
        taskService.cancelAllTasks();
    }

    @DeleteMapping
    public void deleteAll() {
        taskService.deleteAllTasks();
    }
}
