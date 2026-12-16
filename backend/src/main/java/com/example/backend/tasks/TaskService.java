package com.example.backend.tasks;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {
    private static final Long CURRENT_USER_ID = 1L;

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findMyTasks() {
        return taskRepository.findByUserIdOrderByCreatedAtDesc(CURRENT_USER_ID)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }
}
