package com.example.users;

public class EmailAlreadyExistsException extends RuntimeException {
    
    public EmailAlreadyExistsException() {
        super("このメールアドレスはすでに登録されています");
    }
}
