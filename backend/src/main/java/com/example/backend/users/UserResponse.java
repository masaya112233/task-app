package com.example.backend.users;

public record UserResponse(Long id, String email, Role role) {

    /** ユーザーから、画面に返す情報だけを取り出す（パスワードのハッシュ値は含めない）。 */
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
