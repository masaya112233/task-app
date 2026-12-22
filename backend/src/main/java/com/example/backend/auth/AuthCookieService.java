package com.example.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import com.example.backend.users.User;

@Service
public class AuthCookieService {

    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";
    private static final String ACCESS_TOKEN_PATH = "/api";
    private static final String REFRESH_TOKEN_PATH = "/api/auth";

    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final boolean secure;

    public AuthCookieService(
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            @Value("${app.cookie.secure}") boolean secure) {
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.secure = secure;
    }

    /**
     * アクセストークン（JWT）を作り、それを入れた Cookie を返す。
     * Cookie は /api 以下のすべての API に送られ、JWT と同じ期限で消える。
     * HttpOnly で JavaScript から読めなくし、SameSite=Lax でほかのサイトからの POST では送られないようにする。
     */
    public ResponseCookie createAccessTokenCookie(User user) {
        String token = jwtService.createAccessToken(user);

        return ResponseCookie.from(ACCESS_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(ACCESS_TOKEN_PATH)
                .maxAge(jwtService.getAccessTokenTtl())
                .build();
    }

    /**
     * リフレッシュトークンを作って DB に保存し、それを入れた Cookie を返す。
     * Cookie は /api/auth 以下の API（トークンの作り直しやログアウトなど）にだけ送られる。
     */
    public ResponseCookie createRefreshTokenCookie(User user) {
        String token = refreshTokenService.createToken(user);

        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(REFRESH_TOKEN_PATH)
                .maxAge(refreshTokenService.getRefreshTokenTtl())
                .build();
    }

    /** ブラウザに残っている access_token の Cookie を消すための、期限切れの Cookie を返す。 */
    public ResponseCookie createExpiredAccessTokenCookie() {
        return createExpiredCookie(ACCESS_TOKEN_COOKIE, ACCESS_TOKEN_PATH);
    }

    /** ブラウザに残っている refresh_token の Cookie を消すための、期限切れの Cookie を返す。 */
    public ResponseCookie createExpiredRefreshTokenCookie() {
        return createExpiredCookie(REFRESH_TOKEN_COOKIE, REFRESH_TOKEN_PATH);
    }

    /**
     * 中身が空で、有効期限が 0 秒の Cookie を作る。
     * ブラウザは、名前と path が同じ Cookie を受け取ると、持っている Cookie を消す。
     */
    private ResponseCookie createExpiredCookie(String name, String path) {
        return ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(path)
                .maxAge(0)
                .build();
    }
}
