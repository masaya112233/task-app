package com.example.backend.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.backend.users.User;

// refresh_tokens テーブルを読み書きする
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // ハッシュ値でトークンを探す（ステップ12のリフレッシュで使う）
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // そのユーザーのトークンを全部消す（ステップ14のログアウトなどで使う）
    void deleteByUser(User user);
}
