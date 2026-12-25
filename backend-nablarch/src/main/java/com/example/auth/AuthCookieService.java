package com.example.auth;

import com.example.token.JwtClaims;
import com.example.token.JwtService;
import com.example.users.User;

import jakarta.servlet.http.Cookie;

public class AuthCookieService {
    
    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    private static final String ACCESS_TOKEN_PATH = "/api";

    private JwtService jwtService;
    private int accessTokenTtlSeconds;
    private boolean secure;

    /** アクセストークン（JWT）を作り、それを入れた Cookie を返す。Cookie は JWT と同じ期限で消える。 */
    public Cookie createAccessTokenCookie(User user) {
        String token = jwtService.create(new JwtClaims(user.getId(), user.getRole()));

        Cookie cookie = new Cookie(ACCESS_TOKEN_COOKIE, token);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setAttribute("SameSite", "Lax");
        cookie.setPath(ACCESS_TOKEN_PATH);
        cookie.setMaxAge(accessTokenTtlSeconds);
        return cookie;
    }

    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public void setAccessTokenTtlSeconds(int accessTokenTtlSeconds) {
        this.accessTokenTtlSeconds = accessTokenTtlSeconds;
    }

    public void setSecure(boolean secure) {
        this.secure = secure;
    }
}
