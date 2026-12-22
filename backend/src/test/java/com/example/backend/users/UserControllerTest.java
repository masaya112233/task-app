package com.example.backend.users;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.backend.auth.AuthCookieService;
import com.example.backend.auth.CookieBearerTokenResolver;
import com.example.backend.auth.JsonAccessDeniedHandler;
import com.example.backend.auth.JsonAuthenticationEntryPoint;
import com.example.backend.auth.SecurityConfig;
import com.example.backend.auth.UnauthenticatedException;

import jakarta.servlet.http.Cookie;

@WebMvcTest(UserController.class)
@Import({
    SecurityConfig.class,
    CookieBearerTokenResolver.class,
    JsonAuthenticationEntryPoint.class,
    JsonAccessDeniedHandler.class
})
public class UserControllerTest {

    private static final String CREATE_BODY = """
            {"email": "taro@example.com", "password": "password123"}
            """;
    private static final String CHANGE_BODY = """
            {"currentPassword": "oldpassword", "newPassword": "newpassword"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuthCookieService authCookieService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    // id が 1 で、指定した権限（ADMIN / USER）のユーザーとしてログインした状態の Cookie を作る。
    // JWT の role を権限に変える処理（SecurityConfig）も、本物を通る
    private Cookie loginCookie(String role) {
        Jwt token = Jwt.withTokenValue("dummy-token")
                .header("alg", "HS256")
                .subject("1")
                .claim("role", role)
                .build();
        when(jwtDecoder.decode("dummy-token")).thenReturn(token);
        return new Cookie("access_token", "dummy-token");
    }

    private MockHttpServletRequestBuilder createRequest(String body) {
        return post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder changeRequest(String body) {
        return put("/api/users/me/password").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    // ---- ユーザー登録 ----

    @Test
    void 管理者ならユーザーを登録でき201になる() throws Exception {
        when(userService.createUser(new CreateUserRequest("taro@example.com", "password123")))
                .thenReturn(new UserResponse(5L, "taro@example.com", Role.USER));

        mockMvc.perform(createRequest(CREATE_BODY).cookie(loginCookie("ADMIN")).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.email").value("taro@example.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                // パスワードに関する項目を返していないこと
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void 一般ユーザーが登録しようとすると403になる() throws Exception {
        mockMvc.perform(createRequest(CREATE_BODY).cookie(loginCookie("USER")).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("この操作を行う権限がありません"));

        verify(userService, never()).createUser(any());
    }

    @Test
    void ログインせずに登録しようとすると401になる() throws Exception {
        mockMvc.perform(createRequest(CREATE_BODY).with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("ログインしていません"));

        verify(userService, never()).createUser(any());
    }

    @Test
    void 管理者でもCSRFトークンがなければ登録できず403になる() throws Exception {
        mockMvc.perform(createRequest(CREATE_BODY).cookie(loginCookie("ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("リクエストを確認できませんでした。画面を再読み込みしてください"));

        verify(userService, never()).createUser(any());
    }

    @Test
    void 登録の入力内容が正しくなければ400になる() throws Exception {
        mockMvc.perform(createRequest("""
                        {"email": "abc", "password": "password123"}
                        """).cookie(loginCookie("ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("メールアドレスの形式が正しくありません"));

        verify(userService, never()).createUser(any());
    }

    @Test
    void 登録済みのメールアドレスなら409になる() throws Exception {
        when(userService.createUser(any())).thenThrow(new EmailAlreadyExistsException());

        mockMvc.perform(createRequest(CREATE_BODY).cookie(loginCookie("ADMIN")).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("このメールアドレスはすでに登録されています"));
    }

    // ---- パスワード変更 ----

    @Test
    void パスワードを変更すると204になり新しいCookieが付く() throws Exception {
        User user = new User("taro@example.com", "ハッシュ値", Role.USER);
        when(userService.changePassword(1L, new ChangePasswordRequest("oldpassword", "newpassword")))
                .thenReturn(user);
        when(authCookieService.createAccessTokenCookie(user))
                .thenReturn(ResponseCookie.from("access_token", "new-access").build());
        when(authCookieService.createRefreshTokenCookie(user))
                .thenReturn(ResponseCookie.from("refresh_token", "new-refresh").build());

        mockMvc.perform(changeRequest(CHANGE_BODY).cookie(loginCookie("USER")).with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().value("access_token", "new-access"))
                .andExpect(cookie().value("refresh_token", "new-refresh"));
    }

    @Test
    void 現在のパスワードが違えば400になりCookieは付かない() throws Exception {
        when(userService.changePassword(eq(1L), any())).thenThrow(new IncorrectPasswordException());

        mockMvc.perform(changeRequest(CHANGE_BODY).cookie(loginCookie("USER")).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("現在のパスワードが正しくありません"))
                .andExpect(cookie().doesNotExist("access_token"))
                .andExpect(cookie().doesNotExist("refresh_token"));
    }

    @Test
    void パスワード変更の入力内容が正しくなければ400になる() throws Exception {
        mockMvc.perform(changeRequest("""
                        {"currentPassword": "oldpassword", "newPassword": "short"}
                        """).cookie(loginCookie("USER")).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("新しいパスワードは8文字以上で入力してください"));

        verify(userService, never()).changePassword(any(), any());
    }

    @Test
    void ログインせずにパスワードを変更しようとすると401になる() throws Exception {
        mockMvc.perform(changeRequest(CHANGE_BODY).with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(userService, never()).changePassword(any(), any());
    }

    @Test
    void CSRFトークンがなければパスワードを変更できず403になる() throws Exception {
        mockMvc.perform(changeRequest(CHANGE_BODY).cookie(loginCookie("USER")))
                .andExpect(status().isForbidden());

        verify(userService, never()).changePassword(any(), any());
    }

    @Test
    void ユーザーがすでに削除されていれば401になる() throws Exception {
        when(userService.changePassword(eq(1L), any())).thenThrow(new UnauthenticatedException());

        mockMvc.perform(changeRequest(CHANGE_BODY).cookie(loginCookie("USER")).with(csrf()))
                .andExpect(status().isUnauthorized());
    }
}
