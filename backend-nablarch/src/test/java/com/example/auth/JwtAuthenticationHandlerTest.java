package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.example.token.JwtClaims;
import com.example.token.JwtService;

import nablarch.fw.web.HttpResponse;
import nablarch.fw.web.RestMockHttpRequest;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

@RestTest
class JwtAuthenticationHandlerTest {

    RestTestSupport support;

    @Test
    void Cookieがなければ401になること() {
        assertUnauthorized(support.get("/api/tasks"));
    }

    @Test
    void JWTでない値なら401になること() {
        assertUnauthorized(TestLogin.withToken("abc", support.get("/api/tasks")));
    }

    @Test
    void 別の鍵で作られたJWTなら401になること() {
        JwtService other = new JwtService(new byte[32], "task-app", Duration.ofMinutes(15));
        String token = other.create(new JwtClaims(1, "ADMIN"));

        assertUnauthorized(TestLogin.withToken(token, support.get("/api/tasks")));
    }

    @Test
    void 存在しないURLもログインしていなければ401になること() {
        assertUnauthorized(support.get("/api/unknown"));
    }

    private void assertUnauthorized(RestMockHttpRequest request) {
        HttpResponse response = support.sendRequest(request);

        support.assertStatusCode("401 になること", HttpResponse.Status.UNAUTHORIZED, response);
        assertEquals("{\"message\":\"ログインしていません\"}", response.getBodyString());
    }
}
