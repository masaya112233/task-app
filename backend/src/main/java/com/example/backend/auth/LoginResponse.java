package com.example.backend.auth;

import com.example.backend.users.Role;
import com.example.backend.users.User;

public record LoginResponse(Long id, String email, Role role) {

    /** ユーザーから、画面に返す情報だけを取り出す（パスワードのハッシュ値は含めない）。 */
    public static LoginResponse from(User user) {
        return new LoginResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
