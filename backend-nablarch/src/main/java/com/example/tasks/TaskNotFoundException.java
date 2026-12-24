package com.example.tasks;

public class TaskNotFoundException extends RuntimeException {
    
    public TaskNotFoundException() {
        super("タスクが見つかりません");
    }
}
