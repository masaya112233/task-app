package com.example.backend.tasks;

public record TaskResponse(Long id, String title, boolean done) {
    
    public static TaskResponse from(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.isDone());
    }
}
