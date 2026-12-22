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

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration refreshTokenTtl;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    /**
     * 新しいリフレッシュトークンを作り、Cookie に入れるための元の値を返す。
     * DB の中身が漏れても使われないように、DB にはハッシュ値だけを保存する。
     */
    public String createToken(User user) {
        String token = generateRandomToken();

        RefreshToken refreshToken = new RefreshToken(
                user,
                hashToken(token),
                LocalDateTime.now().plus(refreshTokenTtl));
        refreshTokenRepository.save(refreshToken);

        return token;
    }

    /**
     * リフレッシュトークンが有効か確かめ、DB から消して、持ち主のユーザーを返す。
     * 消すのは、同じトークンを二度使えないようにするため。
     * トークンがない、DB に見つからない、期限切れのどれかなら例外を投げる（401 になる）。
     */
    @Transactional
    public User verifyAndDeleteToken(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthenticatedException();
        }

        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hashToken(token))
                .orElseThrow(UnauthenticatedException::new);

        if (refreshToken.isExpired()) {
            throw new UnauthenticatedException();
        }

        refreshTokenRepository.delete(refreshToken);

        return refreshToken.getUser();
    }

    /** リフレッシュトークンの有効期間を返す。Cookie の期限をそろえるために使う。 */
    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    /**
     * リフレッシュトークンを DB から消す。ログアウトで使う。
     * ログアウトは何度行っても成功にするため、トークンがないときや見つからないときは何もしない。
     */
    @Transactional
    public void deleteToken(String token) {
        if (token == null || token.isBlank()) {
            return;
        }

        refreshTokenRepository.findByTokenHash(hashToken(token))
                .ifPresent(refreshTokenRepository::delete);
    }

    /**
     * ユーザーのリフレッシュトークンを全部消す。
     * パスワードを変更したときに、ほかの端末でログインを続けられないようにするために使う。
     */
    @Transactional
    public void deleteAllTokens(User user) {
        refreshTokenRepository.deleteByUser(user);
    }

    /**
     * 推測できないランダムな文字列を作る。
     * 長さは32バイト（256ビット）で、Cookie に入れても問題ない文字だけを使う。
     */
    private String generateRandomToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * トークンを SHA-256 でハッシュ値に変え、16進数の文字列（64文字）で返す。
     * SHA-256 はどの Java でも使えるので、例外になることは実際にはない。
     */
    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 が使えません", e);
        }
    }
}
