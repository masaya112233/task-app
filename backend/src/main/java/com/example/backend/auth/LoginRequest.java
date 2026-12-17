package com.example.backend.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "メールアドレスを入力してください")
        String email,

        @NotBlank(message = "パスワードを入力してください")
        String password) { 
}
