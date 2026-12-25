package com.example.auth;

import java.time.LocalDateTime;

import com.example.token.RandomTokenGenerator;
import com.example.token.TokenHasher;

import nablarch.common.dao.UniversalDao;

/** リフレッシュトークンの発行を行う。 */
public class RefreshTokenService {
    
    private final RandomTokenGenerator randomTokenGenerator = new RandomTokenGenerator();
    private final TokenHasher tokenHasher = new TokenHasher();

    private int ttlSeconds;

    /** 新しいトークンを作り、Cookie に入れるための元の値を返す。DB にはハッシュ値だけを保存する。 */
    public String createToken(Long userId) {
        String token = randomTokenGenerator.generate();
        LocalDateTime now = LocalDateTime.now();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(tokenHasher.hash(token));
        refreshToken.setExpiresAt(now.plusSeconds(ttlSeconds));
        refreshToken.setCreatedAt(now);
        UniversalDao.insert(refreshToken);

        return token;
    }

    public void setTtlSeconds(int ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }
}
