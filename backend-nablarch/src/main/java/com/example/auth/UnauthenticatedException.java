package com.example.auth;

public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException() {
        super("ログインしていません");
    }
}
