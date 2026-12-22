package com.example.backend.users;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    /** メールアドレスが登録されていれば true を返す。 */
    boolean existsByEmail(String email);

    /** メールアドレスが一致するユーザーを探す。 */
    Optional<User> findByEmail(String email);
}
