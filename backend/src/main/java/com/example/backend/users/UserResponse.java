package com.example.backend.users;

// 画面に返すユーザー情報（パスワードのハッシュは含めない）
public record UserResponse(Long id, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
