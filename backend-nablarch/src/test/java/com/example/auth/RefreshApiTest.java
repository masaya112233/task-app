package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;

import com.example.token.JwtClaims;
import com.example.token.JwtService;
import com.example.token.TokenHasher;

import nablarch.common.dao.UniversalDao;
import nablarch.core.repository.SystemRepository;
import nablarch.fw.web.HttpResponse;
import nablarch.fw.web.RestMockHttpRequest;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

/** POST /api/auth/refresh のテスト。 */
@RestTest
class RefreshApiTest {

    RestTestSupport support;

    @Test
    void トークンを新しいものに取り替えられること() {
        saveToken("old-token", LocalDateTime.now().plusDays(1));

        HttpResponse response = refresh("old-token");

        support.assertStatusCode("200 になること", HttpResponse.Status.OK, response);
        assertEquals("{\"id\":101,\"email\":\"user1@example.com\",\"role\":\"USER\"}", response.getBodyString());

        JwtService jwtService = SystemRepository.get("jwtService");
        assertEquals(new JwtClaims(101, "USER"), jwtService.verify(findCookie(response, "access_token")));

        // DB には、新しいトークンだけが残っている
        String newToken = findCookie(response, "refresh_token");
        assertNotEquals("old-token", newToken);
        assertEquals(List.of(new TokenHasher().hash(newToken)), findSavedHashes());
    }

    @Test
    void 同じトークンは二度使えないこと() {
        saveToken("old-token", LocalDateTime.now().plusDays(1));
        refresh("old-token");

        assertUnauthorized(refresh("old-token"));
    }

    @Test
    void 期限切れのトークンは使えないこと() {
        saveToken("old-token", LocalDateTime.now().minusSeconds(1));

        assertUnauthorized(refresh("old-token"));
    }

    @Test
    void 保存されていないトークンは使えないこと() {
        assertUnauthorized(refresh("unknown-token"));
    }

    @Test
    void Cookieがなければ401になること() {
        assertUnauthorized(support.sendRequest(TestCsrf.withToken(support.post("/api/auth/refresh"))));
    }

    private HttpResponse refresh(String token) {
        RestMockHttpRequest request = support.post("/api/auth/refresh");
        request.getHeaderMap().put("Cookie", "refresh_token=" + token);
        return support.sendRequest(TestCsrf.withToken(request));
    }

    private void assertUnauthorized(HttpResponse response) {
        support.assertStatusCode("401 になること", HttpResponse.Status.UNAUTHORIZED, response);
        assertEquals("{\"message\":\"ログインしていません\"}", response.getBodyString());
    }

    private String findCookie(HttpResponse response, String name) {
        return response.getHttpCookies().stream()
                .map(cookie -> cookie.get(name))
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow();
    }

    private void saveToken(String token, LocalDateTime expiresAt) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(101L);
        refreshToken.setTokenHash(new TokenHasher().hash(token));
        refreshToken.setExpiresAt(expiresAt);
        refreshToken.setCreatedAt(LocalDateTime.now());
        TestTransaction.run(() -> UniversalDao.insert(refreshToken));
    }

    private List<String> findSavedHashes() {
        return TestTransaction.execute(() -> UniversalDao.findAll(RefreshToken.class).stream()
                .map(RefreshToken::getTokenHash)
                .toList());
    }
}
