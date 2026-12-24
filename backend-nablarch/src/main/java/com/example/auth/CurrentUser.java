package com.example.auth;

public final class CurrentUser {
    
    private static final Long TEMPORARY_USER_ID = 1L;

    private CurrentUser() {
    }

    public static Long getId() {
        return TEMPORARY_USER_ID;
    }
}
