package com.example.backend.tasks;

public record TaskResponse(Long id, String title, boolean done) {

    /** タスクから、画面に返す情報だけを取り出す。 */
    public static TaskResponse from(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.isDone());
    }
}
