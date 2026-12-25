package com.example.auth;

/**
 * ログインに失敗したことを表す例外。401 になる。
 * どのメールアドレスが登録されているかを知られないように、どちらが間違っているかは伝えない。
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("メールアドレスまたはパスワードが正しくありません");
    }
}