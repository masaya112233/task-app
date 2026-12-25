package com.example.auth;

/** ログインしているが、権限が足りないことを表す例外。403 になる。 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException() {
        super("この操作を行う権限がありません");
    }
}