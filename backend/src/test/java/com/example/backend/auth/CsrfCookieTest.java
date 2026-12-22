package com.example.backend.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.backend.users.Role;
import com.example.backend.users.User;

import jakarta.servlet.http.Cookie;

// 画面と同じように、CSRF トークンを Cookie で受け取り、ヘッダーに入れて送り返す流れを確かめる。
// テスト用の csrf() は、アプリの CSRF の部品を差し替えて後のテストにも影響するので、ここでは使わない。
// 他のテストで使ったアプリを使い回さないように、@DirtiesContext で新しく起動する
@WebMvcTest(AuthController.class)
@Import({
    SecurityConfig.class,
    CookieBearerTokenResolver.class,
    JsonAuthenticationEntryPoint.class,
    JsonAccessDeniedHandler.class
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
public class CsrfCookieTest {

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

    private Cookie getCsrfCookie() throws Exception {
        return mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
    }

    @Test
    void CSRFトークンのCookieはログインせずに受け取れJavaScriptから読める() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    void 受け取ったトークンをヘッダーに入れて送ると通る() throws Exception {
        User user = new User("taro@example.com", "ハッシュ値", Role.USER);
        when(authService.login(any())).thenReturn(user);
        when(authCookieService.createAccessTokenCookie(user))
                .thenReturn(ResponseCookie.from("access_token", "a").build());
        when(authCookieService.createRefreshTokenCookie(user))
                .thenReturn(ResponseCookie.from("refresh_token", "r").build());
        Cookie csrfCookie = getCsrfCookie();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk());
    }

    // 別のサイトからの攻撃では、Cookie は自動で付いても、ヘッダーは付けられない
    @Test
    void Cookieだけでヘッダーがなければ403になる() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .cookie(getCsrfCookie())
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void Cookieとヘッダーの値が違えば403になる() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .cookie(getCsrfCookie())
                        .header("X-XSRF-TOKEN", "wrong")
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isForbidden());
    }
}
