package com.example.backend.tasks;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.auth.CurrentUserId;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** ログイン中のユーザーのタスクを一覧で返す。 */
    @GetMapping
    public List<TaskResponse> getTasks(@CurrentUserId Long userId) {
        return taskService.findMyTasks(userId);
    }

    /** タスクを作成し、201 と作成したタスクを返す。 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(
            @CurrentUserId Long userId,
            @Valid @RequestBody CreateTaskRequest request) {
        return taskService.createTask(userId, request);
    }

    /** URL の id のタスクを編集し、編集後のタスクを返す。自分のタスクでなければ 404 になる。 */
    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @CurrentUserId Long userId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request) {
        return taskService.updateTask(userId, id, request);
    }

    /** URL の id のタスクを削除し、204（返す中身なし）を返す。自分のタスクでなければ 404 になる。 */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@CurrentUserId Long userId, @PathVariable Long id) {
        taskService.deleteTask(userId, id);
    }
}
