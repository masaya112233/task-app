package com.example.backend.tasks;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
    @NotBlank(message = "タスク名を入力してください")
    @Size(max = 200, message = "タスク名は200文字以内で入力してください")
    String title) { 
}
