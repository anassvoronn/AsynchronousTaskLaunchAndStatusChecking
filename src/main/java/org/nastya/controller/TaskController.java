package org.nastya.controller;

import lombok.RequiredArgsConstructor;
import org.nastya.dto.CreateTask;
import org.nastya.dto.Task;
import org.nastya.service.TaskService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @PostMapping
    public Map<String, String> createTask(@RequestBody CreateTask request) {
        String taskId = taskService.createTask(request.getDurationSeconds());
        return Map.of("taskId", taskId);
    }

    @GetMapping("/{taskId}")
    public Task getTask(@PathVariable String taskId) {
        Task task = taskService.getTask(taskId);
        return Task.builder()
                .taskId(task.getTaskId())
                .status(task.getStatus())
                .durationSeconds(task.getDurationSeconds())
                .createdAt(task.getCreatedAt())
                .startedAt(task.getStartedAt())
                .finishedAt(task.getFinishedAt())
                .result(task.getResult())
                .error(task.getError())
                .build();
    }
}
