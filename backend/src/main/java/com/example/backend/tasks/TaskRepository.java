package com.example.backend.tasks;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {
    
    List<Task> findByUserIdOrderByCreatedAtDesc(Long userId);

    // id と持ち主の両方が合うタスクだけを探す（他の人のタスクは見つからない扱いになる）
    Optional<Task> findByIdAndUserId(Long id, Long userId);
}
