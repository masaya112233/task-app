package com.example.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.example.auth.RefreshToken;
import com.example.auth.TestCsrf;
import com.example.auth.TestLogin;
import com.example.auth.TestTransaction;
import com.example.token.TokenHasher;

import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.fw.web.HttpResponse;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

/** PUT /api/users/me/password のテスト。ユーザー101の今のパスワードは password123。 */
@RestTest
class ChangePasswordApiTest {

    RestTestSupport support;

    @BeforeEach
    void トークンを用意する() {
        saveToken(101, "this-device");
        saveToken(101, "other-device");
        saveToken(102, "other-user");
    }

    @Test
    void パスワードを変更できること() {
        HttpResponse response = changePassword(101, "password123", "newpassword");

        support.assertStatusCode("204 になること", HttpResponse.Status.NO_CONTENT, response);
        assertTrue(isPassword("newpassword"));
        assertFalse(isPassword("password123"));
    }

    @Test
    void 変更すると今の端末の新しいトークンだけが残ること() {
        HttpResponse response = changePassword(101, "password123", "newpassword");

        assertTrue(findCookie(response, "access_token").isPresent());
        String newToken = findCookie(response, "refresh_token").orElseThrow();
        // ほかのユーザーのトークンは消えない
        assertEquals(hashes(newToken, "other-user"), findSavedHashes());
    }

    @Test
    void 現在のパスワードが違うと変更できないこと() {
        HttpResponse response = changePassword(101, "wrongpassword", "newpassword");

        assertNotChanged("現在のパスワードが正しくありません", response);
    }

    @Test
    void 新しいパスワードが短いと変更できないこと() {
        HttpResponse response = changePassword(101, "password123", "1234567");

        assertNotChanged("新しいパスワードは8文字以上で入力してください", response);
    }

    @Test
    void 新しいパスワードが長すぎると変更できないこと() {
        HttpResponse response = changePassword(101, "password123", "a".repeat(73));

        assertNotChanged("新しいパスワードが長すぎます（半角72文字以内で入力してください）", response);
    }

    @Test
    void 削除されたユーザーなら401になること() {
        HttpResponse response = changePassword(999, "password123", "newpassword");

        support.assertStatusCode("401 になること", HttpResponse.Status.UNAUTHORIZED, response);
    }

    private HttpResponse changePassword(long userId, String currentPassword, String newPassword) {
        return support.sendRequest(
                TestCsrf.withToken(TestLogin.as(userId, support.put("/api/users/me/password")))
                        .setContentType(MediaType.APPLICATION_JSON)
                        .setBody(Map.of("currentPassword", currentPassword, "newPassword", newPassword)));
    }

    private void assertNotChanged(String message, HttpResponse response) {
        support.assertStatusCode("400 になること", HttpResponse.Status.BAD_REQUEST, response);
        assertEquals("{\"message\":\"" + message + "\"}", response.getBodyString());
        assertTrue(isPassword("password123"));
        assertEquals(hashes("this-device", "other-device", "other-user"), findSavedHashes());
        assertTrue(findCookie(response, "refresh_token").isEmpty());
    }

    private boolean isPassword(String password) {
        User user = TestTransaction.execute(() -> UniversalDao.findById(User.class, 101L));
        return new BCryptPasswordEncoder().matches(password, user.getPasswordHash());
    }

    private Optional<String> findCookie(HttpResponse response, String name) {
        return response.getHttpCookies().stream()
                .map(cookie -> cookie.get(name))
                .filter(Objects::nonNull)
                .findFirst();
    }

    private void saveToken(long userId, String token) {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(new TokenHasher().hash(token));
        refreshToken.setExpiresAt(now.plusDays(1));
        refreshToken.setCreatedAt(now);
        TestTransaction.run(() -> UniversalDao.insert(refreshToken));
    }

    private Set<String> hashes(String... tokens) {
        return List.of(tokens).stream().map(new TokenHasher()::hash).collect(Collectors.toSet());
    }

    private Set<String> findSavedHashes() {
        return TestTransaction.execute(() -> UniversalDao.findAll(RefreshToken.class).stream()
                .map(RefreshToken::getTokenHash)
                .collect(Collectors.toSet()));
    }
}
