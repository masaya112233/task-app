package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.example.token.JwtClaims;
import com.example.token.JwtService;
import com.example.token.TokenHasher;
import com.jayway.jsonpath.JsonPath;

import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.core.repository.SystemRepository;
import nablarch.fw.web.HttpResponse;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

@RestTest
class AuthActionTest {

    RestTestSupport support;

    @Test
    void 正しい情報でログインできること() {
        String sheetName = "正しい情報でログインできること";

        HttpResponse response = login("user1@example.com", "password123");

        support.assertStatusCode(sheetName, HttpResponse.Status.OK, response);
        // 項目が全部一致するかを見るので、パスワードのハッシュが混ざっていれば失敗する
        assertEquals(support.getListMap(sheetName, "expectedUser"), List.of(readBody(response)));
    }

    @Test
    void ログインするとJWTのCookieが返ること() {
        HttpResponse response = login("user1@example.com", "password123");

        JwtService jwtService = SystemRepository.get("jwtService");
        String token = findCookie(response, "access_token").orElseThrow();
        assertEquals(new JwtClaims(101, "USER"), jwtService.verify(token));
    }

    @Test
    void ログインするとリフレッシュトークンがハッシュ値で保存されること() {
        LocalDateTime before = LocalDateTime.now();

        HttpResponse response = login("user1@example.com", "password123");

        String token = findCookie(response, "refresh_token").orElseThrow();
        List<RefreshToken> saved = findSavedRefreshTokens();
        assertEquals(1, saved.size());
        assertEquals(101, saved.get(0).getUserId());
        assertEquals(new TokenHasher().hash(token), saved.get(0).getTokenHash());
        // 期限は、ログインしてから7日後（処理にかかる時間の分だけ幅を持たせる）
        LocalDateTime expiresAt = saved.get(0).getExpiresAt();
        assertFalse(expiresAt.isBefore(before.plusDays(7)));
        assertTrue(expiresAt.isBefore(before.plusDays(7).plusMinutes(1)));
    }

    @Test
    void CSRFトークンをログインせずに受け取れること() {
        HttpResponse response = support.sendRequest(support.get("/api/auth/csrf"));

        support.assertStatusCode("204 になること", HttpResponse.Status.NO_CONTENT, response);
        assertFalse(findCookie(response, "XSRF-TOKEN").orElseThrow().isBlank());
    }

    @Test
    void ログインに失敗するとCookieは返らないこと() {
        HttpResponse response = login("user1@example.com", "wrong-password");

        assertTrue(findCookie(response, "access_token").isEmpty());
        assertTrue(findCookie(response, "refresh_token").isEmpty());
        assertTrue(findSavedRefreshTokens().isEmpty());
    }

    @Test
    void パスワードが違うとログインできないこと() {
        String sheetName = "パスワードが違うとログインできないこと";

        HttpResponse response = login("user1@example.com", "wrong-password");

        support.assertStatusCode(sheetName, HttpResponse.Status.UNAUTHORIZED, response);
        assertEquals(support.getListMap(sheetName, "expectedError"), List.of(readBody(response)));
    }

    @Test
    void 未登録のメールではログインできないこと() {
        String sheetName = "未登録のメールではログインできないこと";

        HttpResponse response = login("unknown@example.com", "password123");

        support.assertStatusCode(sheetName, HttpResponse.Status.UNAUTHORIZED, response);
        assertEquals(support.getListMap(sheetName, "expectedError"), List.of(readBody(response)));
    }

    @Test
    void パスワードが空だとログインできないこと() {
        String sheetName = "パスワードが空だとログインできないこと";

        HttpResponse response = login("user1@example.com", "");

        support.assertStatusCode(sheetName, HttpResponse.Status.BAD_REQUEST, response);
        assertEquals(support.getListMap(sheetName, "expectedError"), List.of(readBody(response)));
    }

    @Test
    void ログイン中のユーザーの情報を取得できること() {
        HttpResponse response = getCurrentUser(101);

        support.assertStatusCode("200 になること", HttpResponse.Status.OK, response);
        assertEquals(
                Map.of("id", "101", "email", "user1@example.com", "role", "USER"),
                readBody(response));
    }

    @Test
    void 削除されたユーザーのJWTなら401になること() {
        HttpResponse response = getCurrentUser(999);

        support.assertStatusCode("401 になること", HttpResponse.Status.UNAUTHORIZED, response);
        assertEquals(Map.of("message", "ログインしていません"), readBody(response));
    }

    private HttpResponse getCurrentUser(long userId) {
        return support.sendRequest(TestLogin.as(userId, support.get("/api/auth/me")));
    }

    private HttpResponse login(String email, String password) {
        return support.sendRequest(
                TestCsrf.withToken(support.post("/api/auth/login"))
                        .setContentType(MediaType.APPLICATION_JSON)
                        .setBody(Map.of("email", email, "password", password)));
    }

    private Optional<String> findCookie(HttpResponse response, String name) {
        return response.getHttpCookies().stream()
                .map(cookie -> cookie.get(name))
                .filter(Objects::nonNull)
                .findFirst();
    }

    private List<RefreshToken> findSavedRefreshTokens() {
        return TestTransaction.execute(() -> List.copyOf(UniversalDao.findAll(RefreshToken.class)));
    }

    /** レスポンスの JSON を読む。Excel の値は全部文字列なので、数も文字列にそろえる。 */
    private Map<String, String> readBody(HttpResponse response) {
        Map<String, Object> body = JsonPath.read(response.getBodyString(), "$");
        return body.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> String.valueOf(entry.getValue())));
    }
}
