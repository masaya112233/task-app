package com.example.token;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

class JwtServiceTest {

    // テスト専用の鍵（ちょうど 32 バイト）
    private static final byte[] SECRET = "test-secret-key-0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final byte[] OTHER_SECRET = "other-secret-key-123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final String ISSUER = "task-app";
    private static final Duration TTL = Duration.ofMinutes(15);

    private final JwtService jwtService = new JwtService(SECRET, ISSUER, TTL);

    @Test
    void 作ったJWTを確認すると元のユーザーIDとroleが返る() {
        JwtClaims claims = new JwtClaims(5, "ADMIN");

        String token = jwtService.create(claims);

        assertEquals(claims, jwtService.verify(token));
    }

    @Test
    void 別の鍵で署名されたJWTは拒否する() {
        JwtService other = new JwtService(OTHER_SECRET, ISSUER, TTL);

        assertInvalid(other.create(new JwtClaims(5, "ADMIN")));
    }

    @Test
    void 別の発行者のJWTは拒否する() {
        JwtService other = new JwtService(SECRET, "other-app", TTL);

        assertInvalid(other.create(new JwtClaims(5, "ADMIN")));
    }

    @Test
    void 期限切れのJWTは拒否する() {
        // 有効期間をマイナスにして、作った時点で期限が切れている JWT にする
        JwtService expired = new JwtService(SECRET, ISSUER, Duration.ofMinutes(-1));

        assertInvalid(expired.create(new JwtClaims(5, "ADMIN")));
    }

    @Test
    void 署名なしのJWTは拒否する() {
        String token = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("5")
                .withExpiresAt(Instant.now().plus(TTL))
                .withClaim("role", "ADMIN")
                .sign(Algorithm.none());

        assertInvalid(token);
    }

    @Test
    void 期限が入っていないJWTは拒否する() {
        String token = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("5")
                .withClaim("role", "ADMIN")
                .sign(Algorithm.HMAC256(SECRET));

        assertInvalid(token);
    }

    @Test
    void ユーザーIDが数字でないJWTは拒否する() {
        String token = JWT.create()
                .withIssuer(ISSUER)
                .withSubject("abc")
                .withExpiresAt(Instant.now().plus(TTL))
                .withClaim("role", "ADMIN")
                .sign(Algorithm.HMAC256(SECRET));

        assertInvalid(token);
    }

    @Test
    void JWTの形でない文字列は拒否する() {
        assertInvalid("abc");
    }

    @Test
    void 鍵が32バイト未満ならJwtServiceを作れない() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService(new byte[31], ISSUER, TTL));
    }

    @Test
    void roleを指定しなければJWTにroleの項目が入らない() {
        String token = jwtService.create(new JwtClaims(5));

        assertTrue(JWT.decode(token).getClaim("role").isMissing());
        assertEquals(new JwtClaims(5, null), jwtService.verify(token));
    }

    private void assertInvalid(String token) {
        assertThrows(InvalidJwtException.class, () -> jwtService.verify(token));
    }
}