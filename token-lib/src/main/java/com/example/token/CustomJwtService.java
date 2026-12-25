package com.example.token;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;

/**
 * 中身を自由に決められる JWT の作成と確認を行う。
 *
 * <p>注意：JwtService と一緒に使うときは、issuer を必ず違う値にする。
 * 鍵と issuer が両方同じだと、このクラスで作った JWT が JwtService の検証に通り、
 * ログイン済みとして扱われるおそれがある。
 */
public class CustomJwtService {

    // HS256 では、鍵が 32 バイト（256 ビット）より短いと安全でない
    private static final int MIN_SECRET_BYTES = 32;

    private final Algorithm algorithm;
    private final String issuer;
    private final Duration ttl;
    private final JWTVerifier verifier;

    /** JWT の署名に使う秘密鍵、発行者、有効期間を受け取る。鍵が短すぎれば、使い始める前に気づけるように例外を投げる。 */
    public CustomJwtService(byte[] secret, String issuer, Duration ttl) {
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("秘密鍵は32バイト以上にしてください");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.issuer = issuer;
        this.ttl = ttl;
        this.verifier = JWT.require(algorithm)
                .withIssuer(issuer)
                .withClaimPresence("exp")
                .build();
    }

    /** 渡された項目を入れた JWT を作る。 */
    public String create(Map<String, ?> claims) {
        Instant now = Instant.now();

        // 発行者と期限を使う側に上書きされないように、渡された項目を先に入れる
        return JWT.create()
                .withPayload(claims)
                .withIssuer(issuer)
                .withIssuedAt(now)
                .withExpiresAt(now.plus(ttl))
                .sign(algorithm);
    }

    /**
     * JWT の署名・発行者・期限を確かめ、中身を全部返す。
     *
     * @throws InvalidJwtException JWT が正しくないとき
     */
    public Map<String, Object> verify(String token) {
        try {
            Map<String, Object> claims = new HashMap<>();
            verifier.verify(token).getClaims()
                    .forEach((name, claim) -> claims.put(name, claim.as(Object.class)));
            return claims;
        } catch (JWTVerificationException e) {
            throw new InvalidJwtException("JWT が正しくありません", e);
        }
    }
}