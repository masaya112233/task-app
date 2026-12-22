package com.example.backend.tasks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.backend.auth.UnauthenticatedException;
import com.example.backend.users.Role;
import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    private final User user = new User("taro@example.com", "hash", Role.USER);

    @Test
    void 自分のタスクならタイトルと完了状態を変更できる() {
        Task task = new Task(user, "古いタイトル");
        when(taskRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.updateTask(1L, 10L, new UpdateTaskRequest("新しいタイトル", true));

        assertThat(response.title()).isEqualTo("新しいタイトル");
        assertThat(response.done()).isTrue();
    }

    @Test
    void 編集するタスクが見つからなければ例外になる() {
        // 他の人のタスクのときも、同じように「見つからない」になる
        when(taskRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());
        UpdateTaskRequest request = new UpdateTaskRequest("新しいタイトル", true);

        assertThatThrownBy(() -> taskService.updateTask(1L, 10L, request))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void 自分のタスクなら削除できる() {
        Task task = new Task(user, "タイトル");
        when(taskRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(task));

        taskService.deleteTask(1L, 10L);

        verify(taskRepository).delete(task);
    }

    @Test
    void 削除対象のタスクが見つからなければエラーになる() {
        when(taskRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.deleteTask(1L, 10L))
                .isInstanceOf(TaskNotFoundException.class);

        verify(taskRepository, never()).delete(any());
    }

    @Test
    void 自分のタスクの一覧を取得できる() {
        Task task1 = new Task(user, "買い物");
        Task task2 = new Task(user, "掃除");
        when(taskRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(task1, task2));

        List<TaskResponse> response = taskService.findMyTasks(1L);

        assertThat(response).extracting(TaskResponse::title).containsExactly("買い物", "掃除");
    }

    @Test
    void タスクを作成すると前後の空白が除かれて未完了になる() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.createTask(1L, new CreateTaskRequest("  買い物  "));

        assertThat(response.title()).isEqualTo("買い物");
        assertThat(response.done()).isFalse();
    }

    @Test
    void ユーザーが見つからなければタスクを作成できない() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        CreateTaskRequest request = new CreateTaskRequest("買い物");

        assertThatThrownBy(() -> taskService.createTask(1L, request))
                .isInstanceOf(UnauthenticatedException.class);

        verify(taskRepository, never()).save(any());
    }

    @Test
    void タスクがなければ空の一覧を返す() {
        when(taskRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        assertThat(taskService.findMyTasks(1L)).isEmpty();
    }

    @Test
    void 編集すると前後の空白が除かれ完了から未完了にも戻せる() {
        Task task = new Task(user, "古いタイトル");
        task.setDone(true);
        when(taskRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(task));

        taskService.updateTask(1L, 10L, new UpdateTaskRequest("  新しいタイトル  ", false));

        assertThat(task.getTitle()).isEqualTo("新しいタイトル");
        assertThat(task.isDone()).isFalse();
    }
}
