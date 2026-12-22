package com.example.backend.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "メールアドレスを入力してください")
        String email,

        @NotBlank(message = "パスワードを入力してください")
        String password) {

    /** ログにパスワードが出ないように、*** に置き換えて表示する。 */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
