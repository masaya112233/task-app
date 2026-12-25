package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.token.TokenHasher;

import nablarch.common.dao.UniversalDao;
import nablarch.fw.web.HttpCookie;
import nablarch.fw.web.HttpResponse;
import nablarch.fw.web.RestMockHttpRequest;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

/** POST /api/auth/logout のテスト。 */
@RestTest
class LogoutApiTest {

    RestTestSupport support;

    @Test
    void この端末のトークンだけが消えること() {
        saveToken("this-device");
        saveToken("other-device");

        HttpResponse response = logout("this-device");

        support.assertStatusCode("204 になること", HttpResponse.Status.NO_CONTENT, response);
        assertEquals(List.of(new TokenHasher().hash("other-device")), findSavedHashes());
    }

    @Test
    void ブラウザのCookieが2つとも消えること() {
        HttpResponse response = logout("this-device");

        assertExpired(response, "access_token", "/api");
        assertExpired(response, "refresh_token", "/api/auth");
    }

    @Test
    void ログインしていなくても成功すること() {
        HttpResponse response = support.sendRequest(TestCsrf.withToken(support.post("/api/auth/logout")));

        support.assertStatusCode("204 になること", HttpResponse.Status.NO_CONTENT, response);
    }

    private HttpResponse logout(String token) {
        RestMockHttpRequest request = support.post("/api/auth/logout");
        request.getHeaderMap().put("Cookie", "refresh_token=" + token);
        return support.sendRequest(TestCsrf.withToken(request));
    }

    /** ブラウザは、名前と path が同じで期限が 0 秒の Cookie を受け取ると、持っている Cookie を消す。 */
    private void assertExpired(HttpResponse response, String name, String path) {
        HttpCookie cookie = response.getHttpCookies().stream()
                .filter(c -> c.containsKey(name))
                .findFirst()
                .orElseThrow();
        assertEquals("", cookie.get(name));
        assertEquals(path, cookie.getPath());
        assertEquals(0, cookie.getMaxAge());
    }

    private void saveToken(String token) {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(101L);
        refreshToken.setTokenHash(new TokenHasher().hash(token));
        refreshToken.setExpiresAt(now.plusDays(1));
        refreshToken.setCreatedAt(now);
        TestTransaction.run(() -> UniversalDao.insert(refreshToken));
    }

    private List<String> findSavedHashes() {
        return TestTransaction.execute(() -> UniversalDao.findAll(RefreshToken.class).stream()
                .map(RefreshToken::getTokenHash)
                .toList());
    }
}
