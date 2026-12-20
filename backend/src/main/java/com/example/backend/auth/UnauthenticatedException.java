package com.example.backend.auth;

public class UnauthenticatedException extends RuntimeException {
    
    public UnauthenticatedException() {
        super("ログインしていません");
    }
}
