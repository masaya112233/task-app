package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import com.example.backend.users.Role;
import com.example.backend.users.User;

@ExtendWith(MockitoExtension.class)
public class AuthCookieServiceTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    private final User user = new User("taro@example.com", "ハッシュ値", Role.USER);

    private AuthCookieService createService(boolean secure) {
        return new AuthCookieService(jwtService, refreshTokenService, secure);
    }

    // どの Cookie にも共通で必要な、安全のための設定を確かめる
    private void assertSafe(ResponseCookie cookie) {
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
    }

    @Test
    void アクセストークンのCookieを作れる() {
        when(jwtService.createAccessToken(user)).thenReturn("jwt-value");
        when(jwtService.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(15));

        ResponseCookie cookie = createService(false).createAccessTokenCookie(user);

        assertThat(cookie.getName()).isEqualTo("access_token");
        assertThat(cookie.getValue()).isEqualTo("jwt-value");
        assertThat(cookie.getPath()).isEqualTo("/api");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofMinutes(15));
        assertSafe(cookie);
    }

    @Test
    void リフレッシュトークンのCookieを作れる() {
        when(refreshTokenService.createToken(user)).thenReturn("refresh-value");
        when(refreshTokenService.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));

        ResponseCookie cookie = createService(false).createRefreshTokenCookie(user);

        assertThat(cookie.getName()).isEqualTo("refresh_token");
        assertThat(cookie.getValue()).isEqualTo("refresh-value");
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(7));
        assertSafe(cookie);
    }

    // 名前と path が作ったときと同じでないと、ブラウザは Cookie を消してくれない
    @Test
    void 削除用のCookieは名前とpathが同じで期限が0秒になる() {
        ResponseCookie access = createService(false).createExpiredAccessTokenCookie();
        ResponseCookie refresh = createService(false).createExpiredRefreshTokenCookie();

        assertThat(access.getName()).isEqualTo("access_token");
        assertThat(access.getPath()).isEqualTo("/api");
        assertThat(refresh.getName()).isEqualTo("refresh_token");
        assertThat(refresh.getPath()).isEqualTo("/api/auth");
        for (ResponseCookie cookie : new ResponseCookie[] {access, refresh}) {
            assertThat(cookie.getValue()).isEmpty();
            assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
            assertSafe(cookie);
        }
    }

    @Test
    void ログイン用のヘッダーには2つのトークンのCookieが入る() {
        when(jwtService.createAccessToken(user)).thenReturn("jwt-value");
        when(jwtService.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(15));
        when(refreshTokenService.createToken(user)).thenReturn("refresh-value");
        when(refreshTokenService.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));

        HttpHeaders headers = createService(false).createLoginHeaders(user);

        assertThat(headers.get(HttpHeaders.SET_COOKIE)).satisfiesExactly(
                access -> assertThat(access).startsWith("access_token=jwt-value;"),
                refresh -> assertThat(refresh).startsWith("refresh_token=refresh-value;"));
    }

    @Test
    void ログアウト用のヘッダーには2つのCookieを消す指示が入る() {
        HttpHeaders headers = createService(false).createLogoutHeaders();

        assertThat(headers.get(HttpHeaders.SET_COOKIE)).satisfiesExactly(
                access -> assertThat(access).startsWith("access_token=;").contains("Max-Age=0"),
                refresh -> assertThat(refresh).startsWith("refresh_token=;").contains("Max-Age=0"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void Secureは設定のとおりになる(boolean secure) {
        when(jwtService.createAccessToken(user)).thenReturn("jwt-value");
        when(jwtService.getAccessTokenTtl()).thenReturn(Duration.ofMinutes(15));
        when(refreshTokenService.createToken(user)).thenReturn("refresh-value");
        when(refreshTokenService.getRefreshTokenTtl()).thenReturn(Duration.ofDays(7));
        AuthCookieService service = createService(secure);

        assertThat(service.createAccessTokenCookie(user).isSecure()).isEqualTo(secure);
        assertThat(service.createRefreshTokenCookie(user).isSecure()).isEqualTo(secure);
        assertThat(service.createExpiredAccessTokenCookie().isSecure()).isEqualTo(secure);
        assertThat(service.createExpiredRefreshTokenCookie().isSecure()).isEqualTo(secure);
    }
}
