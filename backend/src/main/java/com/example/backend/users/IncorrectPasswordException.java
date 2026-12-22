package com.example.backend.users;

public class IncorrectPasswordException extends RuntimeException {

    public IncorrectPasswordException() {
        super("現在のパスワードが正しくありません");
    }
}
