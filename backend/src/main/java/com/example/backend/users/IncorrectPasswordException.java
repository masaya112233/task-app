package com.example.backend.users;

// パスワード変更で、現在のパスワードが間違っているときに投げる例外
public class IncorrectPasswordException extends RuntimeException {

    public IncorrectPasswordException() {
        super("現在のパスワードが正しくありません");
    }
}
