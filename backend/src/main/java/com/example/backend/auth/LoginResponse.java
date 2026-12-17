package com.example.backend.auth;

import com.example.backend.users.Role;
import com.example.backend.users.User;

public record LoginResponse(Long id, String email, Role role) {
    
    // User エンティティから作るための便利メソッド
    public static LoginResponse from(User user) {
        return new LoginResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
