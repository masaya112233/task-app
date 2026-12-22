package com.example.backend.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.backend.users.User;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /** ハッシュ値が一致するトークンを探す。 */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** 指定したユーザーのトークンを全部消す。 */
    void deleteByUser(User user);
}
