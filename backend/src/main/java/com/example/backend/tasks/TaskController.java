package com.example.backend.tasks;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;                              
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;              
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;             
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;           
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

// /api/tasks へのリクエストを受け付けるクラス
@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<TaskResponse> getTasks(@AuthenticationPrincipal Jwt jwt) {
        // JWT の sub（ログイン中のユーザーの id）を取り出して Service に渡す
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.findMyTasks(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTaskRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.createTask(userId, request);
    }

    // {id} の部分（例：/api/tasks/5 の 5）を @PathVariable で受け取る
    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.updateTask(userId, id, request);
    }

    // 削除に成功したら、返す中身がないので 204 No Content を返す
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Long userId = Long.valueOf(jwt.getSubject());
        taskService.deleteTask(userId, id);
    }
}
