package com.example.auth;

import nablarch.core.ThreadContext;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long getId() {
        return Long.valueOf(ThreadContext.getUserId());
    }
}