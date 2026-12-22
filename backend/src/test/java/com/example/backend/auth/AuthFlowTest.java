package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.users.Role;
import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

// 本物の DB を使い、ログインからログアウトまでの流れを確かめる（終わると DB の変更は取り消される）
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AuthFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // SQL を直接実行する道具
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // JPA が覚えている内容を DB に送ったり（flush）、忘れさせたり（clear）する道具
    @Autowired
    private EntityManager entityManager;

    private User taro;

    @BeforeEach
    void ユーザーを用意する() {
        taro = userRepository.save(
                new User("taro@test.example.com", passwordEncoder.encode("password123"), Role.USER));
    }

    private MockHttpServletResponse login() throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "taro@test.example.com", "password": "password123"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse();
    }

    @Test
    void ログインするとそのCookieで自分の情報を取得できる() throws Exception {
        Cookie accessToken = login().getCookie("access_token");

        mockMvc.perform(get("/api/auth/me").cookie(accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taro.getId()))
                .andExpect(jsonPath("$.email").value("taro@test.example.com"));
    }

    @Test
    void 登録されていないメールアドレスではログインできない() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "nobody@test.example.com", "password": "password123"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void リフレッシュトークンは元の値のままDBに保存されない() throws Exception {
        String token = login().getCookie("refresh_token").getValue();
        entityManager.flush();

        String saved = jdbcTemplate.queryForObject(
                "SELECT token_hash FROM refresh_tokens WHERE user_id = ?", String.class, taro.getId());
        assertThat(saved).hasSize(64).isNotEqualTo(token);
    }

    @Test
    void 更新すると新しいCookieが使え古いリフレッシュトークンは使えなくなる() throws Exception {
        Cookie oldToken = login().getCookie("refresh_token");

        MockHttpServletResponse response = mockMvc.perform(
                        post("/api/auth/refresh").with(csrf()).cookie(oldToken))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        // 新しいアクセストークンで API を呼べる
        mockMvc.perform(get("/api/auth/me").cookie(response.getCookie("access_token")))
                .andExpect(status().isOk());
        // 古いリフレッシュトークンは一度使ったので、もう使えない
        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(oldToken))
                .andExpect(status().isUnauthorized());
        // 新しいリフレッシュトークンは使える
        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(response.getCookie("refresh_token")))
                .andExpect(status().isOk());
    }

    @Test
    void 期限切れのリフレッシュトークンでは更新できない() throws Exception {
        Cookie refreshToken = login().getCookie("refresh_token");
        entityManager.flush();
        // 期限を過去の日時に書き換える
        jdbcTemplate.update(
                "UPDATE refresh_tokens SET expires_at = expires_at - INTERVAL '8' DAY WHERE user_id = ?",
                taro.getId());
        entityManager.clear();

        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refreshToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ログアウトするとそのリフレッシュトークンは使えなくなる() throws Exception {
        Cookie refreshToken = login().getCookie("refresh_token");

        mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(refreshToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refreshToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ログアウトしても他の端末のログインは続く() throws Exception {
        Cookie pc = login().getCookie("refresh_token");
        Cookie phone = login().getCookie("refresh_token");

        mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(pc))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(phone))
                .andExpect(status().isOk());
    }
}
