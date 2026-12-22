package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.backend.users.Role;
import com.example.backend.users.User;

// JwtConfig の本物の部品を使い、「作った JWT を読み取れるか」を確かめる（JwtConfig のテストも兼ねる）
public class JwtServiceTest {

    private final JwtConfig config = new JwtConfig();
    // テスト用の鍵。本物の JWT_SECRET は使わない
    private final SecretKey key = createKey('a');
    private final JwtEncoder encoder = config.jwtEncoder(key);
    private final JwtDecoder decoder = config.jwtDecoder(key);
    private final JwtService jwtService = new JwtService(encoder, Duration.ofMinutes(15));

    private SecretKey createKey(char c) {
        byte[] bytes = String.valueOf(c).repeat(32).getBytes();
        return config.jwtSecretKey(Base64.getEncoder().encodeToString(bytes));
    }

    private User createUser() {
        User user = new User("taro@example.com", "ハッシュ値", Role.ADMIN);
        // id は DB が決めるので setter がない。テストのときだけ直接入れる
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    @Test
    void 作ったJWTにユーザーの情報と15分の期限が入っている() {
        Jwt jwt = decoder.decode(jwtService.createAccessToken(createUser()));

        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("task-app");
        assertThat(jwt.getClaimAsString("email")).isEqualTo("taro@example.com");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("ADMIN");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void JWTにパスワードのハッシュ値は入っていない() {
        Jwt jwt = decoder.decode(jwtService.createAccessToken(createUser()));

        assertThat(jwt.getClaims()).containsOnlyKeys("iss", "sub", "iat", "exp", "email", "role");
    }

    @Test
    void 別の鍵で署名されたJWTは受け付けない() {
        JwtService attacker = new JwtService(config.jwtEncoder(createKey('b')), Duration.ofMinutes(15));
        String token = attacker.createAccessToken(createUser());

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void 期限切れのJWTは受け付けない() {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(Instant.now().minus(Duration.ofHours(1)))
                .expiresAt(Instant.now().minus(Duration.ofMinutes(30)))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void 有効期限の設定を取得できる() {
        assertThat(jwtService.getAccessTokenTtl()).isEqualTo(Duration.ofMinutes(15));
    }
}
