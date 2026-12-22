package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import jakarta.servlet.http.Cookie;

public class CookieBearerTokenResolverTest {

    private final CookieBearerTokenResolver resolver = new CookieBearerTokenResolver();

    @Test
    void access_tokenのCookieからJWTを取り出す() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tasks");
        request.setCookies(new Cookie("other", "x"), new Cookie("access_token", "jwt-value"));

        assertThat(resolver.resolve(request)).isEqualTo("jwt-value");
    }

    @Test
    void Cookieがなければnullを返す() {
        assertThat(resolver.resolve(new MockHttpServletRequest("GET", "/api/tasks"))).isNull();
    }

    @Test
    void AuthorizationヘッダーのJWTは使わない() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/tasks");
        request.addHeader("Authorization", "Bearer jwt-value");

        assertThat(resolver.resolve(request)).isNull();
    }

    // 期限切れの JWT が残っていても、ログインや更新ができるようにするため
    @ParameterizedTest
    @ValueSource(strings = {"/api/auth/login", "/api/auth/refresh", "/api/auth/logout", "/api/auth/csrf"})
    void ログイン不要のAPIではCookieがあっても読まない(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.setCookies(new Cookie("access_token", "jwt-value"));

        assertThat(resolver.resolve(request)).isNull();
    }
}
