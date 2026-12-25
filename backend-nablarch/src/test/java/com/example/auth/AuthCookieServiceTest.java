package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.token.JwtClaims;
import com.example.token.JwtService;
import com.example.users.User;

import jakarta.servlet.http.Cookie;

class AuthCookieServiceTest {

    private final JwtService jwtService = new JwtService(new byte[32], "task-app", Duration.ofMinutes(15));
    private final AuthCookieService authCookieService = new AuthCookieService();

    @BeforeEach
    void setUp() {
        authCookieService.setJwtService(jwtService);
        authCookieService.setAccessTokenTtlSeconds(900);
        authCookieService.setRefreshTokenTtlSeconds(604800);
    }

    @Test
    void ユーザーのJWTがCookieに入ること() {
        Cookie cookie = createAccessTokenCookie();

        assertEquals("access_token", cookie.getName());
        assertEquals(new JwtClaims(101, "USER"), jwtService.verify(cookie.getValue()));
    }

    @Test
    void Cookieに安全のための設定が付いていること() {
        Cookie cookie = createAccessTokenCookie();

        assertTrue(cookie.isHttpOnly());
        assertEquals("Lax", cookie.getAttribute("SameSite"));
        assertEquals("/api", cookie.getPath());
        assertEquals(900, cookie.getMaxAge());
    }

    @Test
    void リフレッシュトークンのCookieは認証のAPIにだけ送られること() {
        Cookie cookie = authCookieService.createRefreshTokenCookie("token-a");

        assertEquals("refresh_token", cookie.getName());
        assertEquals("token-a", cookie.getValue());
        assertTrue(cookie.isHttpOnly());
        assertEquals("Lax", cookie.getAttribute("SameSite"));
        assertEquals("/api/auth", cookie.getPath());
        assertEquals(604800, cookie.getMaxAge());
    }

    @Test
    void CSRFトークンのCookieはすべての画面のJavaScriptから読めること() {
        Cookie cookie = authCookieService.createCsrfTokenCookie();

        assertEquals("XSRF-TOKEN", cookie.getName());
        assertFalse(cookie.isHttpOnly());
        assertEquals("Lax", cookie.getAttribute("SameSite"));
        assertEquals("/", cookie.getPath());
        // -1 は、ブラウザを閉じるまで
        assertEquals(-1, cookie.getMaxAge());
    }

    @Test
    void CSRFトークンは毎回違う値になること() {
        assertNotEquals(
                authCookieService.createCsrfTokenCookie().getValue(),
                authCookieService.createCsrfTokenCookie().getValue());
    }

    @Test
    void Secureは設定に合わせて付くこと() {
        authCookieService.setSecure(false);
        assertFalse(createAccessTokenCookie().getSecure());

        authCookieService.setSecure(true);
        assertTrue(createAccessTokenCookie().getSecure());
    }

    private Cookie createAccessTokenCookie() {
        User user = new User();
        user.setId(101L);
        user.setRole("USER");

        return authCookieService.createAccessTokenCookie(user);
    }
}
