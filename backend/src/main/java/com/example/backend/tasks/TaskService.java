package com.example.backend.tasks;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

@Service
public class TaskService {
    private static final Long CURRENT_USER_ID = 21L;

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findMyTasks() {
        return taskRepository.findByUserIdOrderByCreatedAtDesc(CURRENT_USER_ID)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional
    public TaskResponse create(CreateTaskRequest request) {

        User user = userRepository.findById(CURRENT_USER_ID).orElseThrow();

        Task task = new Task(user, request.title().trim());
        Task saved = taskRepository.save(task);

        return TaskResponse.from(saved);
    }
}
