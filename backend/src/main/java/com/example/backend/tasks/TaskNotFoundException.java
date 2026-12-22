package com.example.backend.tasks;

// タスクが存在しない、または他の人のタスクのときに投げる例外
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException() {
        super("タスクが見つかりません");
    }
}
