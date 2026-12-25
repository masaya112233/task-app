package com.example.auth;

/** CSRF トークンが正しくないことを表す例外。403 になる。 */
public class InvalidCsrfTokenException extends RuntimeException {

    public InvalidCsrfTokenException() {
        super("リクエストを確認できませんでした。画面を再読み込みしてください");
    }
}
