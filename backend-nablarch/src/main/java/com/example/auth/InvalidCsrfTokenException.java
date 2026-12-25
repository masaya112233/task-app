package com.example.auth;

public class InvalidCsrfTokenException extends RuntimeException {

    public InvalidCsrfTokenException() {
        super("リクエストを確認できませんでした。画面を再読み込みしてください");
    }
}
