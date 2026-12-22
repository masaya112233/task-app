package com.example.backend.tasks;

public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException() {
        super("タスクが見つかりません");
    }
}
