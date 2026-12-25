package com.example.tasks;

/** タスクの API が返す JSON。画面で使う項目だけを返すため、Task とは別に用意する。 */
public record TaskResponse(Long id, String title, boolean done) {
    
    /** Task から、画面で使う項目だけを取り出す。 */
    public static TaskResponse from(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.isDone());
    }
}
