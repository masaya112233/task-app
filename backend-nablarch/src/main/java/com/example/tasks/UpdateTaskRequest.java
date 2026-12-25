package com.example.tasks;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * タスクを編集する API が受け取る JSON。
 * done は、送られてこなかったこと（null）を調べられるように、boolean ではなく Boolean にする。
 */
public record UpdateTaskRequest(
    @NotBlank(message = "タスク名を入力してください")
    @Size(max = 200, message = "タスク名は200文字以内で入力してください")
    String title,

    @NotNull(message = "完了状態を指定してください")
    Boolean done) {  
}
