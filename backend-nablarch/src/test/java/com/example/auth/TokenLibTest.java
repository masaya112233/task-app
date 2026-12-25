package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.example.token.JwtClaims;
import com.example.token.JwtService;

class TokenLibTest {

    @Test
    void tokenLibのJWTを作って確認できる() {
        JwtService jwtService = new JwtService(new byte[32], "task-app", Duration.ofMinutes(15));
        JwtClaims claims = new JwtClaims(1, "ADMIN");

        assertEquals(claims, jwtService.verify(jwtService.create(claims)));
    }
}