package org.nastya.repository;

import lombok.extern.slf4j.Slf4j;
import org.nastya.dto.Task;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class TaskRegistry {

    private final Map<UUID, Task> tasks = new ConcurrentHashMap<>();

    public void save(Task task) {
        tasks.put(task.getTaskId(), task);
    }

    public Task get(UUID taskId) {
        return tasks.get(taskId);
    }

    public List<Task> getAll() {
        return new ArrayList<>(tasks.values());
    }

    public int size() {
        return tasks.size();
    }

    public void clear() {
        tasks.clear();
    }
}
