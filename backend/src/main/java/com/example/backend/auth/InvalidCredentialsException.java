package com.example.backend.auth;

public class InvalidCredentialsException extends RuntimeException{
    
    public InvalidCredentialsException() {
        super("メールアドレスまたはパスワードが正しくありません");
    }
}
