package com.example.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import com.example.backend.users.User;

@Service
public class AuthCookieService {

    // Cookie の名前（ステップ5で Cookie から読み取るときにも使う）
    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    // リフレッシュトークンを入れる Cookie の名前
    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";
    // access_token を送る範囲（/api 以下のすべての API）
    private static final String ACCESS_TOKEN_PATH = "/api";
    // refresh_token を送る範囲（/api/auth 以下。refresh とログアウトで使う）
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

    // ユーザーのアクセストークン（JWT）を作り、それを入れた Cookie を返す
    public ResponseCookie createAccessTokenCookie(User user) {
        String token = jwtService.createAccessToken(user);

        return ResponseCookie.from(ACCESS_TOKEN_COOKIE, token)
                .httpOnly(true)                          // JavaScript から読めなくする
                .secure(secure)                          // true なら HTTPS のときだけ送る
                .sameSite("Lax")                         // ほかのサイトからの POST では送らない
                .path(ACCESS_TOKEN_PATH)                            // /api 以下へのリクエストのときだけ送る
                .maxAge(jwtService.getAccessTokenTtl())  // JWT の有効期限（15分）とそろえる
                .build();
    }

    // リフレッシュトークンを作って DB に保存し、それを入れた Cookie を返す
    public ResponseCookie createRefreshTokenCookie(User user) {
        String token = refreshTokenService.createToken(user);

        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(REFRESH_TOKEN_PATH)                        // 更新 API のときだけ送る
                .maxAge(refreshTokenService.getRefreshTokenTtl()) // 7日とそろえる
                .build();
    }

    // access_token の Cookie を消すための Cookie を返す（ログアウトで使う）
    public ResponseCookie createExpiredAccessTokenCookie() {
        return createExpiredCookie(ACCESS_TOKEN_COOKIE, ACCESS_TOKEN_PATH);
    }

    // refresh_token の Cookie を消すための Cookie を返す（ログアウトで使う）
    public ResponseCookie createExpiredRefreshTokenCookie() {
        return createExpiredCookie(REFRESH_TOKEN_COOKIE, REFRESH_TOKEN_PATH);
    }

    // 中身を空にし、有効期限を 0 秒にした Cookie を作る。
    // ブラウザは、名前と path が同じ Cookie を受け取ると、それを消してくれる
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
