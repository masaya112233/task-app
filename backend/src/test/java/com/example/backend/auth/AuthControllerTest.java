package com.example.backend.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.example.backend.users.Role;
import com.example.backend.users.User;

import jakarta.servlet.http.Cookie;

@WebMvcTest(AuthController.class)
@Import({
    SecurityConfig.class,
    CookieBearerTokenResolver.class,
    JsonAuthenticationEntryPoint.class,
    JsonAccessDeniedHandler.class
})
public class AuthControllerTest {

    private static final String LOGIN_BODY = """
            {"email": "taro@example.com", "password": "password123"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private AuthCookieService authCookieService;

    @MockitoBean
    private RefreshTokenService refreshTokenService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private User createUser() {
        User user = new User("taro@example.com", "ハッシュ値", Role.USER);
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    private void prepareCookies(User user) {
        when(authCookieService.createAccessTokenCookie(user))
                .thenReturn(ResponseCookie.from("access_token", "new-access").build());
        when(authCookieService.createRefreshTokenCookie(user))
                .thenReturn(ResponseCookie.from("refresh_token", "new-refresh").build());
    }

    // ---- ログイン ----

    @Test
    void ログインするとユーザー情報と2つのCookieが返る() throws Exception {
        User user = createUser();
        when(authService.login(new LoginRequest("taro@example.com", "password123"))).thenReturn(user);
        prepareCookies(user);

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("taro@example.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                // パスワードのハッシュ値やトークンを、本文で返していないこと
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(cookie().value("access_token", "new-access"))
                .andExpect(cookie().value("refresh_token", "new-refresh"));
    }

    @Test
    void ログインに失敗すると401になりCookieは付かない() throws Exception {
        when(authService.login(any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("メールアドレスまたはパスワードが正しくありません"))
                .andExpect(cookie().doesNotExist("access_token"))
                .andExpect(cookie().doesNotExist("refresh_token"));
    }

    @Test
    void ログインの入力が空欄なら400になる() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "taro@example.com", "password": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("パスワードを入力してください"));

        verify(authService, never()).login(any());
    }

    @Test
    void ログインのJSONが壊れていれば400になる() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("リクエストの形式が正しくありません"));
    }

    // ---- トークンの更新 ----

    @Test
    void 更新するとユーザー情報と新しいCookieが返る() throws Exception {
        User user = createUser();
        when(refreshTokenService.verifyAndDeleteToken("old-refresh")).thenReturn(user);
        prepareCookies(user);

        mockMvc.perform(post("/api/auth/refresh").with(csrf())
                        .cookie(new Cookie("refresh_token", "old-refresh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("taro@example.com"))
                .andExpect(cookie().value("access_token", "new-access"))
                .andExpect(cookie().value("refresh_token", "new-refresh"));
    }

    @Test
    void 更新用のCookieがなければ401になる() throws Exception {
        when(refreshTokenService.verifyAndDeleteToken(null)).thenThrow(new UnauthenticatedException());

        mockMvc.perform(post("/api/auth/refresh").with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("ログインしていません"))
                .andExpect(cookie().doesNotExist("access_token"));
    }

    // ---- ログアウト ----

    @Test
    void ログアウトするとトークンを取り消しCookieを消す() throws Exception {
        when(authCookieService.createExpiredAccessTokenCookie())
                .thenReturn(ResponseCookie.from("access_token", "").maxAge(0).build());
        when(authCookieService.createExpiredRefreshTokenCookie())
                .thenReturn(ResponseCookie.from("refresh_token", "").maxAge(0).build());

        mockMvc.perform(post("/api/auth/logout").with(csrf())
                        .cookie(new Cookie("refresh_token", "old-refresh")))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("access_token", 0))
                .andExpect(cookie().maxAge("refresh_token", 0));

        verify(refreshTokenService).deleteToken("old-refresh");
    }

    @Test
    void ログインしていなくてもログアウトは204になる() throws Exception {
        when(authCookieService.createExpiredAccessTokenCookie())
                .thenReturn(ResponseCookie.from("access_token", "").maxAge(0).build());
        when(authCookieService.createExpiredRefreshTokenCookie())
                .thenReturn(ResponseCookie.from("refresh_token", "").maxAge(0).build());

        mockMvc.perform(post("/api/auth/logout").with(csrf()))
                .andExpect(status().isNoContent());
    }

    // ---- CSRF ----

    @ParameterizedTest
    @ValueSource(strings = {"/api/auth/login", "/api/auth/refresh", "/api/auth/logout"})
    void ログイン不要のAPIでもCSRFトークンがなければ403になる(String url) throws Exception {
        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("リクエストを確認できませんでした。画面を再読み込みしてください"));
    }

    // ---- ログイン中のユーザー ----

    @Test
    void ログイン中のユーザー情報を取得できる() throws Exception {
        when(jwtDecoder.decode("dummy-token")).thenReturn(Jwt.withTokenValue("dummy-token")
                .header("alg", "HS256").subject("1").claim("role", "USER").build());
        when(authService.getCurrentUser(1L)).thenReturn(createUser());

        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("access_token", "dummy-token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("taro@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void ログインしていなければユーザー情報は401になる() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("ログインしていません"));
    }

    @Test
    void JWTが壊れているか期限切れなら401になる() throws Exception {
        when(jwtDecoder.decode("broken")).thenThrow(new BadJwtException("壊れた JWT"));

        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("access_token", "broken")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("ログインしていません"));
    }

    @Test
    void JWTは正しくてもユーザーがいなければ401になる() throws Exception {
        when(jwtDecoder.decode("dummy-token")).thenReturn(Jwt.withTokenValue("dummy-token")
                .header("alg", "HS256").subject("1").claim("role", "USER").build());
        when(authService.getCurrentUser(1L)).thenThrow(new UnauthenticatedException());

        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("access_token", "dummy-token")))
                .andExpect(status().isUnauthorized());
    }
}
