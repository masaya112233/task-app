package com.example.backend.tasks;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.users.User;
import com.example.backend.users.UserRepository;
import com.example.backend.auth.UnauthenticatedException;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findMyTasks(Long userId) {
        return taskRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional
    public TaskResponse createTask(Long userId, CreateTaskRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);

        Task task = new Task(user, request.title().trim());
        Task savedTask = taskRepository.save(task);

        return TaskResponse.from(savedTask);
    }

    @Transactional
    public TaskResponse updateTask(Long userId, Long taskId, UpdateTaskRequest request) {

        Task task = taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(TaskNotFoundException::new);

        // @Transactional の中で値を変えると、終わるときに JPA が自動で UPDATE 文を実行する（save は不要）
        task.setTitle(request.title().trim());
        task.setDone(request.done());

        return TaskResponse.from(task);
    }

    @Transactional
    public void deleteTask(Long userId, Long taskId) {

        // 自分のタスクだけを探す。なければ（他の人のタスクも含む）404 にする
        Task task = taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(TaskNotFoundException::new);

        taskRepository.delete(task);
    }
}
