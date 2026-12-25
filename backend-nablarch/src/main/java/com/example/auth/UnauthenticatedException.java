package com.example.auth;

/**
 * ログインしていないこと（期限切れも含む）を表す例外。401 になる。
 * フロントは 401 を受け取ると、トークンを取り替えてから同じリクエストを送り直す。
 */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException() {
        super("ログインしていません");
    }
}
