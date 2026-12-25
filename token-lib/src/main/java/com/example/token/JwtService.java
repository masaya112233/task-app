package com.example.token;

import java.time.Duration;
import java.time.Instant;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTCreator;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;

/**
 * ログインに使う JWT の作成と確認を行う。
 * 署名があるので、中身を書き換えられても気づける。ただし中身は誰でも読めるので、秘密の情報は入れない。
 */
public class JwtService {
    
    // HS256 では、鍵が 32 バイト（256 ビット）より短いと安全でない
    private static final int MIN_SECRET_BYTES = 32;

    private final Algorithm algorithm;
    private final String issuer;
    private final Duration ttl;
    private final JWTVerifier verifier;

    /** JWT の署名に使う秘密鍵、発行者、有効期間を受け取る。鍵が短すぎれば、使い始める前に気づけるように例外を投げる。 */
    public JwtService(byte[] secret, String issuer, Duration ttl) {
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("秘密鍵は32バイト以上にしてください");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.issuer = issuer;
        this.ttl = ttl;
        // 期限は「入っているときだけ」確認されるので、sub と exp が無い JWT も拒否する
        this.verifier = JWT.require(algorithm)
                .withIssuer(issuer)
                .withClaimPresence("sub")
                .withClaimPresence("exp")
                .build();
    }

    /** ユーザー ID と role を入れた JWT を作る。role は指定があるときだけ入れる。 */
    public String create(JwtClaims claims) {
        Instant now = Instant.now();

        JWTCreator.Builder builder = JWT.create()
                .withIssuer(issuer)
                .withSubject(String.valueOf(claims.userId()))
                .withIssuedAt(now)
                .withExpiresAt(now.plus(ttl));
        // null のまま渡すと "role":null が入るので、指定があるときだけ入れる
        if (claims.role() != null) {
            builder.withClaim("role", claims.role());
        }
        return builder.sign(algorithm);
    }

    /**
     * JWT の署名・発行者・期限を確かめ、中身を返す。
     *
     * @throws InvalidJwtException JWT が正しくないとき
     */
    public JwtClaims verify(String token) {
        try {
            DecodedJWT jwt = verifier.verify(token);
            long userId = Long.parseLong(jwt.getSubject());
            String role = jwt.getClaim("role").asString();
            return new JwtClaims(userId, role);
        } catch (JWTVerificationException | NumberFormatException e) {
            throw new InvalidJwtException("JWT が正しくありません", e);
        }
    }
}
