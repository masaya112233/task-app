package com.example.backend.tasks;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.auth.UnauthenticatedException;
import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    /** ユーザーのタスクを、作成日時の新しい順に返す。 */
    @Transactional(readOnly = true)
    public List<TaskResponse> findMyTasks(Long userId) {
        return taskRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    /** タスク名の前後の空白を除いて、新しいタスクを保存する。ユーザーが見つからなければ例外を投げる。 */
    @Transactional
    public TaskResponse createTask(Long userId, CreateTaskRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);

        Task task = new Task(user, request.title().trim());
        Task savedTask = taskRepository.save(task);

        return TaskResponse.from(savedTask);
    }

    /**
     * 自分のタスクの名前と完了状態を変更する。ほかの人のタスクや、存在しないタスクなら例外を投げる。
     * @Transactional の中で値を変えると、終わるときに JPA が自動で DB を更新するので、save は呼ばなくてよい。
     */
    @Transactional
    public TaskResponse updateTask(Long userId, Long taskId, UpdateTaskRequest request) {

        Task task = taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(TaskNotFoundException::new);

        task.setTitle(request.title().trim());
        task.setDone(request.done());

        return TaskResponse.from(task);
    }

    /** 自分のタスクを削除する。ほかの人のタスクや、存在しないタスクなら例外を投げる。 */
    @Transactional
    public void deleteTask(Long userId, Long taskId) {

        Task task = taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(TaskNotFoundException::new);

        taskRepository.delete(task);
    }
}
