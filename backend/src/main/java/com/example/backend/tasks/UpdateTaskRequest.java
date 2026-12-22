package com.example.backend.tasks;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// タスク編集のリクエスト。編集後のタイトルと完了状態を両方送ってもらう
public record UpdateTaskRequest(
    @NotBlank(message = "タスク名を入力してください")
    @Size(max = 200, message = "タスク名は200文字以内で入力してください")
    String title,

    // boolean ではなく Boolean にして、送り忘れ（null）を見つけられるようにする
    @NotNull(message = "完了状態を指定してください")
    Boolean done) {
}
