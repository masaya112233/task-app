package com.example.backend.auth;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.example.backend.users.User;

@Service
public class JwtService {
    
    private final JwtEncoder jwtEncoder;
    private final Duration accessTokenTtl;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.access-token-ttl}") Duration accessTokenTtl) {
        this.jwtEncoder = jwtEncoder;
        this.accessTokenTtl = accessTokenTtl;
    }

    // ユーザーの情報を入れたアクセストークンを作る
    public String createAccessToken(User user) {
        Instant now = Instant.now();

        // JWT の中身（クレーム）
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("task-app")                             // 発行者
                .subject(String.valueOf(user.getId()))          // 誰のトークンか（ユーザーの id）
                .issuedAt(now)                                  // 発行日時
                .expiresAt(now.plus(accessTokenTtl))            // 有効期限
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .build();

        // 署名の方式（HS256）を指定する
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    // アクセストークンの有効期限（Cookie の有効期限をそろえるために使う）
    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }
}
