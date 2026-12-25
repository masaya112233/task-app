package com.example.token;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

class CustomJwtServiceTest {

    // テスト専用の鍵（ちょうど 32 バイト）
    private static final byte[] SECRET = "test-secret-key-0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final byte[] OTHER_SECRET = "other-secret-key-123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final String ISSUER = "task-app-custom";
    private static final Duration TTL = Duration.ofMinutes(15);

    private final CustomJwtService service = new CustomJwtService(SECRET, ISSUER, TTL);

    @Test
    void 自由に決めた項目を入れて確認すると同じ値が返る() {
        String token = service.create(Map.of("email", "taro@example.com", "admin", true, "tags", List.of("a", "b")));

        Map<String, Object> claims = service.verify(token);

        assertEquals("taro@example.com", claims.get("email"));
        assertEquals(true, claims.get("admin"));
        assertEquals(List.of("a", "b"), claims.get("tags"));
    }

    @Test
    void longで入れた小さい数はIntegerで返る() {
        Map<String, Object> claims = service.verify(service.create(Map.of("teamId", 5L)));

        assertEquals(5, claims.get("teamId"));
    }

    @Test
    void 発行者と期限は使う側から上書きできない() {
        String token = service.create(Map.of("iss", "other-app", "exp", Instant.now().plus(Duration.ofDays(365))));

        Map<String, Object> claims = service.verify(token);

        assertEquals(ISSUER, claims.get("iss"));
        long issuedAt = ((Number) claims.get("iat")).longValue();
        long expiresAt = ((Number) claims.get("exp")).longValue();
        assertEquals(TTL.toSeconds(), expiresAt - issuedAt);
    }

    @Test
    void 別の鍵や別の発行者や期限切れのJWTは拒否する() {
        Map<String, String> claims = Map.of("email", "taro@example.com");

        assertInvalid(new CustomJwtService(OTHER_SECRET, ISSUER, TTL).create(claims));
        assertInvalid(new CustomJwtService(SECRET, "other-app", TTL).create(claims));
        assertInvalid(new CustomJwtService(SECRET, ISSUER, Duration.ofMinutes(-1)).create(claims));
    }

    @Test
    void 期限なしや署名なしのJWTとJWTでない文字列は拒否する() {
        assertInvalid(JWT.create().withIssuer(ISSUER).sign(Algorithm.HMAC256(SECRET)));
        assertInvalid(JWT.create().withIssuer(ISSUER).withExpiresAt(Instant.now().plus(TTL)).sign(Algorithm.none()));
        assertInvalid("abc");
    }

    @Test
    void 発行者を分ければJwtServiceでは使えない() {
        JwtService loginJwtService = new JwtService(SECRET, "task-app", TTL);
        String token = service.create(Map.of("sub", "1", "role", "ADMIN"));

        assertThrows(InvalidJwtException.class, () -> loginJwtService.verify(token));
    }

    @Test
    void 鍵が32バイト未満なら作れない() {
        assertThrows(IllegalArgumentException.class,
                () -> new CustomJwtService(new byte[31], ISSUER, TTL));
    }

    private void assertInvalid(String token) {
        assertThrows(InvalidJwtException.class, () -> service.verify(token));
    }
}
