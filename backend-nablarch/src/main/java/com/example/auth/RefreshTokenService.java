package com.example.auth;

import java.time.LocalDateTime;
import java.util.Map;

import com.example.token.RandomTokenGenerator;
import com.example.token.TokenHasher;

import nablarch.common.dao.NoDataException;
import nablarch.common.dao.UniversalDao;

/**
 * リフレッシュトークンの発行・確認・削除を行う。
 * 長く使えるトークンなので、途中で使えなくできるように DB で管理する。
 */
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

    /**
     * 有効なトークンか確かめて DB から消し、持ち主のユーザー ID を返す。
     * 消すのは、同じトークンを二度使えないようにするため。
     */
    public Long consumeToken(String token) {
        RefreshToken refreshToken = findValidToken(token);

        // 同じトークンが同時に届いたときは、先に消したほうだけを成功にする
        if (UniversalDao.delete(refreshToken) == 0) {
            throw new UnauthenticatedException();
        }

        return refreshToken.getUserId();
    }

    /** トークンを DB から消す。ログアウトは何度行っても成功にするため、有効なトークンがなければ何もしない。 */
    public void deleteToken(String token) {
        try {
            consumeToken(token);
        } catch (UnauthenticatedException ex) {
            // もう使えないトークンなので、消す必要がない
        }
    }

    /** すべての端末をログインし直しにするため、ユーザーのトークンを全部消す。 */
    public void deleteAllTokens(Long userId) {
        UniversalDao.batchDelete(
                UniversalDao.findAllBySqlFile(RefreshToken.class, "FIND_BY_USER_ID", Map.of("userId", userId)));
    }

    /**
     * DB から、期限内のトークンを探す。なければ 401 にする。
     * DB にはハッシュ値しかないので、受け取った値も同じ方法でハッシュ値にしてから探す。
     */
    private RefreshToken findValidToken(String token) {
        if (token == null) {
            throw new UnauthenticatedException();
        }
        try {
            return UniversalDao.findBySqlFile(
                    RefreshToken.class,
                    "FIND_VALID_BY_TOKEN_HASH",
                    Map.of("tokenHash", tokenHasher.hash(token), "now", LocalDateTime.now()));
        } catch (NoDataException ex) {
            throw new UnauthenticatedException();
        }
    }

    // この setter は、Nablarch が XML に書かれた値を渡すために使う
    public void setTtlSeconds(int ttlSeconds) {
        this.ttlSeconds = ttlSeconds;
    }
}
