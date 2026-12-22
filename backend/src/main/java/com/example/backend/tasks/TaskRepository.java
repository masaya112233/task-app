package com.example.backend.tasks;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {

    /** 指定したユーザーのタスクを、作成日時の新しい順に取り出す。 */
    List<Task> findByUserIdOrderByCreatedAtDesc(Long userId);

    /** id と持ち主の両方が一致するタスクを探す。ほかの人のタスクは、見つからない扱いになる。 */
    Optional<Task> findByIdAndUserId(Long id, Long userId);
}
