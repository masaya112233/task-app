package com.example.backend.users;

// 登録しようとしたメールアドレスが、すでに使われているときに投げる例外
public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException() {
        super("このメールアドレスはすでに登録されています");
    }
}
