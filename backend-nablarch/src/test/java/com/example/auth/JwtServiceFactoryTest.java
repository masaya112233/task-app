package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.example.token.JwtClaims;
import com.example.token.JwtService;

import nablarch.core.repository.SystemRepository;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

@RestTest
class JwtServiceFactoryTest {

    RestTestSupport support;

    @Test
    void 設定ファイルに登録したJwtServiceを取り出して使えること() {
        JwtService jwtService = SystemRepository.get("jwtService");
        JwtClaims claims = new JwtClaims(1, "ADMIN");

        assertEquals(claims, jwtService.verify(jwtService.create(claims)));
    }
}
