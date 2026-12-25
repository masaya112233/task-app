package com.example.tasks;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * タスクを追加する API が受け取る JSON。
 * 追加したばかりのタスクは必ず未完了なので、完了したかどうかは受け取らない。
 */
public record CreateTaskRequest(
    @NotBlank(message = "タスク名を入力してください")
    @Size(max = 200, message = "タスク名は200文字以内で入力してください")
    String title) { 
}
