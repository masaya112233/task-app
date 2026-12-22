package com.example.backend.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.Cookie;

// 本物の DB を使い、ユーザー登録とパスワード変更の流れを確かめる（終わると DB の変更は取り消される）
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class UserFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void 管理者と一般ユーザーを用意する() {
        String hash = passwordEncoder.encode("password123");
        userRepository.save(new User("boss@test.example.com", hash, Role.ADMIN));
        userRepository.save(new User("taro@test.example.com", hash, Role.USER));
    }

    private ResultActions tryLogin(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }

    private MockHttpServletResponse login(String email) throws Exception {
        return tryLogin(email, "password123").andExpect(status().isOk()).andReturn().getResponse();
    }

    private ResultActions createUser(Cookie accessToken, String body) throws Exception {
        return mockMvc.perform(post("/api/users").with(csrf()).cookie(accessToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions changePassword(Cookie accessToken, String current, String next) throws Exception {
        return mockMvc.perform(put("/api/users/me/password").with(csrf()).cookie(accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"currentPassword": "%s", "newPassword": "%s"}
                        """.formatted(current, next)));
    }

    // ---- ユーザー登録 ----

    @Test
    void 管理者が登録したユーザーでログインできる() throws Exception {
        Cookie admin = login("boss@test.example.com").getCookie("access_token");

        createUser(admin, """
                {"email": "new@test.example.com", "password": "newuser123"}
                """).andExpect(status().isCreated());

        tryLogin("new@test.example.com", "newuser123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"));
        // DB にはパスワードがそのまま保存されていないこと
        assertThat(userRepository.findByEmail("new@test.example.com").orElseThrow().getPasswordHash())
                .isNotEqualTo("newuser123");
    }

    @Test
    void 登録のときに権限をADMINと送ってもUSERになる() throws Exception {
        Cookie admin = login("boss@test.example.com").getCookie("access_token");

        createUser(admin, """
                {"email": "new@test.example.com", "password": "newuser123", "role": "ADMIN"}
                """).andExpect(status().isCreated());

        // 余計な項目の role は無視される
        assertThat(userRepository.findByEmail("new@test.example.com").orElseThrow().getRole())
                .isEqualTo(Role.USER);
    }

    @Test
    void 一般ユーザーは登録できない() throws Exception {
        Cookie taro = login("taro@test.example.com").getCookie("access_token");

        createUser(taro, """
                {"email": "new@test.example.com", "password": "newuser123"}
                """).andExpect(status().isForbidden());

        assertThat(userRepository.existsByEmail("new@test.example.com")).isFalse();
    }

    @Test
    void 登録済みのメールアドレスは409になる() throws Exception {
        Cookie admin = login("boss@test.example.com").getCookie("access_token");

        createUser(admin, """
                {"email": "taro@test.example.com", "password": "newuser123"}
                """).andExpect(status().isConflict());
    }

    @Test
    void 同じメールアドレスはDBの制約でも登録できない() {
        // UserService の確認をすり抜けても、最後は DB の UNIQUE 制約で止まる
        User duplicated = new User("taro@test.example.com", "ハッシュ値", Role.USER);

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicated))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---- パスワード変更 ----

    @Test
    void 変更すると新しいパスワードでだけログインできる() throws Exception {
        Cookie taro = login("taro@test.example.com").getCookie("access_token");

        changePassword(taro, "password123", "changed456").andExpect(status().isNoContent());

        tryLogin("taro@test.example.com", "password123").andExpect(status().isUnauthorized());
        tryLogin("taro@test.example.com", "changed456").andExpect(status().isOk());
    }

    @Test
    void 変更すると他の端末は更新できず操作した端末は続けられる() throws Exception {
        Cookie otherDevice = login("taro@test.example.com").getCookie("refresh_token");
        Cookie myDevice = login("taro@test.example.com").getCookie("access_token");

        MockHttpServletResponse response = changePassword(myDevice, "password123", "changed456")
                .andExpect(status().isNoContent())
                .andReturn().getResponse();

        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(otherDevice))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(response.getCookie("refresh_token")))
                .andExpect(status().isOk());
    }

    @Test
    void 変更しても他のユーザーのログインは続く() throws Exception {
        Cookie boss = login("boss@test.example.com").getCookie("refresh_token");
        Cookie taro = login("taro@test.example.com").getCookie("access_token");

        changePassword(taro, "password123", "changed456").andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(boss))
                .andExpect(status().isOk());
    }

    @Test
    void 現在のパスワードが違えば変更されない() throws Exception {
        Cookie taro = login("taro@test.example.com").getCookie("access_token");

        changePassword(taro, "wrongpassword", "changed456").andExpect(status().isBadRequest());

        tryLogin("taro@test.example.com", "password123").andExpect(status().isOk());
    }
}
