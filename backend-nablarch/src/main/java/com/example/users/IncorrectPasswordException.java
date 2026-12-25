package com.example.users;

/**
 * パスワードの変更で、現在のパスワードが違うことを表す例外。400 になる。
 * 401 にすると、フロントがログイン切れと判断してしまうため。
 */
public class IncorrectPasswordException extends RuntimeException {

    public IncorrectPasswordException() {
        super("現在のパスワードが正しくありません");
    }
}