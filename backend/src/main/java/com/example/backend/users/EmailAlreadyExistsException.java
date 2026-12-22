package com.example.backend.users;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException() {
        super("このメールアドレスはすでに登録されています");
    }
}
