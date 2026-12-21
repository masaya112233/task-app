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
                .path("/api")                            // /api 以下へのリクエストのときだけ送る
                .maxAge(jwtService.getAccessTokenTtl())  // JWT の有効期限（15分）とそろえる
                .build();
    }

    // リフレッシュトークンを作って DB に保存し、それを入れた Cookie を返す
    public ResponseCookie createRefreshTokenCookie(User user) {
        String token = refreshTokenService.create(user);

        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/api/auth/refresh")                        // 更新 API のときだけ送る
                .maxAge(refreshTokenService.getRefreshTokenTtl()) // 7日とそろえる
                .build();
    }
}
