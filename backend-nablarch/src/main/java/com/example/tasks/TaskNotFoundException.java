package com.example.tasks;

/**
 * タスクがないことを表す例外。404 になる。
 * ほかの人のタスクがあることを知られないように、ほかの人のタスクを指定されたときにも使う。
 */
public class TaskNotFoundException extends RuntimeException {
    
    public TaskNotFoundException() {
        super("タスクが見つかりません");
    }
}
