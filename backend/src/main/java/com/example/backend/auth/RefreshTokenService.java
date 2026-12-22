package com.example.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.users.User;

@Service
public class RefreshTokenService {
    
    // トークンの長さ（32バイト = 256ビット。当てずっぽうでは当たらない長さ）
    private static final int TOKEN_BYTES = 32;

    // 予測できない乱数を作る道具（パスワードやトークン向け）
    private final SecureRandom secureRandom = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration refreshTokenTtl;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    // 新しいリフレッシュトークンを作って DB に保存し、元の文字列を返す（これを Cookie に入れる）
    public String createToken(User user) {
        String token = generateRandomToken();

        // DB には元の文字列ではなくハッシュ値を保存する
        RefreshToken refreshToken = new RefreshToken(
                user,
                hashToken(token),
                LocalDateTime.now().plus(refreshTokenTtl));
        refreshTokenRepository.save(refreshToken);

        return token;
    }

    // 受け取ったリフレッシュトークンを確かめて使い切り（DB から消す）、持ち主のユーザーを返す
    // 見つからない・期限切れなら例外（→ 401）
    @Transactional
    public User verifyAndDeleteToken(String token) {
        // Cookie が送られてこなかった
        if (token == null || token.isBlank()) {
            throw new UnauthenticatedException();
        }

        // DB にはハッシュ値で保存しているので、ハッシュ値にしてから探す
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hashToken(token))
                .orElseThrow(UnauthenticatedException::new);

        // 期限切れなら失敗
        if (refreshToken.isExpired()) {
            throw new UnauthenticatedException();
        }

        // 一度使ったトークンは消す（ローテーション：同じトークンは二度と使えない）
        refreshTokenRepository.delete(refreshToken);

        return refreshToken.getUser();
    }

    // リフレッシュトークンの有効期限（Cookie の有効期限をそろえるために使う）
    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    // 受け取ったリフレッシュトークンを取り消す（DB から消す）。ログアウトで使う。
    // トークンがない・見つからないときは何もしない（ログアウトは何度押しても成功にするため）
    @Transactional
    public void deleteToken(String token) {
        // Cookie が送られてこなかった（もうログアウト済みなど）
        if (token == null || token.isBlank()) {
            return;
        }

        // 見つかったときだけ消す
        refreshTokenRepository.findByTokenHash(hashToken(token))
                .ifPresent(refreshTokenRepository::delete);
    }

    // そのユーザーのリフレッシュトークンを全部取り消す。パスワード変更で使う
    @Transactional
    public void deleteAllTokens(User user) {
        refreshTokenRepository.deleteByUser(user);
    }

    // ランダムな文字列を作る（Cookie に入れても問題ない文字だけを使う）
    private String generateRandomToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // SHA-256 のハッシュ値を16進数の文字列（64文字）にする
    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 はどの Java にも必ずあるので、ここに来ることはない
            throw new IllegalStateException("SHA-256 が使えません", e);
        }
    }
}
