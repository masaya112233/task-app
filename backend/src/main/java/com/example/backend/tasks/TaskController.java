package com.example.backend.tasks;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;                              
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;              
import org.springframework.web.bind.annotation.RequestBody;             
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;           
import org.springframework.web.bind.annotation.RestController;

// /api/tasks へのリクエストを受け付けるクラス
@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<TaskResponse> getTasks() {
        return taskService.findMyTasks();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(@Valid @RequestBody CreateTaskRequest request) {
        return taskService.create(request);
    }
}
