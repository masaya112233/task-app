package com.example.backend.tasks;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.backend.auth.CookieBearerTokenResolver;
import com.example.backend.auth.JsonAccessDeniedHandler;
import com.example.backend.auth.JsonAuthenticationEntryPoint;
import com.example.backend.auth.SecurityConfig;

import jakarta.servlet.http.Cookie;

// TaskController とその周りだけを起動する（DB は使わない）
@WebMvcTest(TaskController.class)
// 本物のセキュリティ設定を読み込む
@Import({
    SecurityConfig.class,
    CookieBearerTokenResolver.class,
    JsonAuthenticationEntryPoint.class,
    JsonAccessDeniedHandler.class
})
public class TaskControllerTest {
    
    // リクエストを送る道具
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    // 起動に必要なので、偽物を置いておく
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void ログインしていなければ401になる() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void ログインしていれば自分のタスク一覧が返る() throws Exception {
        when(taskService.findMyTasks(1L)).thenReturn(List.of(new TaskResponse(10L, "買い物", false)));

        mockMvc.perform(get("/api/tasks")
                        // id が 1 のユーザーでログインした状態にする
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].title").value("買い物"))
                .andExpect(jsonPath("$[0].done").value(false));
    }

    @Test
    void タスクを作成すると201になる() throws Exception {
        when(taskService.createTask(eq(1L), any())).thenReturn(new TaskResponse(10L, "買い物", false));

        mockMvc.perform(post("/api/tasks")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("買い物"));
    }

    @Test
    void タイトルが空なら400になる() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("タスク名を入力してください"));

        // 入力チェックで止まり、Service までは進んでいないこと
        verify(taskService, never()).createTask(any(), any());
    }

    @Test
    void 編集するタスクが見つからなければ404になる() throws Exception {
        // 準備：ユーザー1がタスク10を編集しようとしたら、「見つからない」例外を投げる
        when(taskService.updateTask(eq(1L), eq(10L), any())).thenThrow(new TaskNotFoundException());

        mockMvc.perform(put("/api/tasks/10")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物", "done": true}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("タスクが見つかりません"));
    }

    @Test
    void 削除すると204になる() throws Exception {
        mockMvc.perform(delete("/api/tasks/10")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isNoContent());

        // ログイン中のユーザーの id と、URL のタスクの id が Service に渡されたこと
        verify(taskService).deleteTask(1L, 10L);
    }

    // ここから CSRF のテスト。
    // jwt() を使うと CSRF のチェックが省かれるので、本番と同じように Cookie でログインした状態を作る
    private Cookie loginCookie() {
        Jwt token = Jwt.withTokenValue("dummy-token")
                .header("alg", "HS256")
                .subject("1")
                .claim("role", "USER")
                .build();
        when(jwtDecoder.decode("dummy-token")).thenReturn(token);
        return new Cookie("access_token", "dummy-token");
    }

    @Test
    void ログイン中でもCSRFトークンがなければ403になる() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .cookie(loginCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isForbidden());

        verify(taskService, never()).createTask(any(), any());
    }

    @Test
    void ログイン中でもCSRFトークンが間違っていれば403になる() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .cookie(loginCookie())
                        .with(csrf().useInvalidToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isForbidden());

        verify(taskService, never()).createTask(any(), any());
    }

    @Test
    void ログイン中でCSRFトークンが正しければ作成できる() throws Exception {
        when(taskService.createTask(eq(1L), any())).thenReturn(new TaskResponse(10L, "買い物", false));

        mockMvc.perform(post("/api/tasks")
                        .cookie(loginCookie())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isCreated());
    }

    // 編集と削除でも、CSRF トークンがなければ止まること
    @Test
    void ログイン中でもCSRFトークンがなければ編集と削除は403になる() throws Exception {
        Cookie cookie = loginCookie();

        mockMvc.perform(put("/api/tasks/10")
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物", "done": true}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/tasks/10").cookie(cookie))
                .andExpect(status().isForbidden());

        verify(taskService, never()).updateTask(any(), any(), any());
        verify(taskService, never()).deleteTask(any(), any());
    }

    // ここから、残りの API の形式のテスト
    @Test
    void ログインしていなければ作成と編集と削除は401になる() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/tasks/10")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物", "done": true}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/tasks/10").with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    @Test
    void タスクがなければ空の一覧が返る() throws Exception {
        when(taskService.findMyTasks(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/tasks")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 編集すると200になり編集後のタスクが返る() throws Exception {
        when(taskService.updateTask(1L, 10L, new UpdateTaskRequest("掃除", true)))
                .thenReturn(new TaskResponse(10L, "掃除", true));

        mockMvc.perform(put("/api/tasks/10")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "掃除", "done": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("掃除"))
                .andExpect(jsonPath("$.done").value(true));
    }

    @Test
    void 編集で完了状態を送り忘れると400になる() throws Exception {
        mockMvc.perform(put("/api/tasks/10")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("完了状態を指定してください"));

        verify(taskService, never()).updateTask(any(), any(), any());
    }

    @Test
    void 削除するタスクが見つからなければ404になる() throws Exception {
        // delete は値を返さないので、when(...) ではなく doThrow(...).when(偽物) の順に書く
        doThrow(new TaskNotFoundException()).when(taskService).deleteTask(1L, 10L);

        mockMvc.perform(delete("/api/tasks/10")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("タスクが見つかりません"));
    }

    // 途中で切れた JSON、本文なし、型の間違い（文字列を true / false にできない）
    @ParameterizedTest
    @ValueSource(strings = {"{", "", "{\"title\": \"買い物\", \"done\": \"abc\"}"})
    void JSONの形式が正しくなければ400になる(String body) throws Exception {
        mockMvc.perform(put("/api/tasks/10")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("リクエストの形式が正しくありません"));
    }

    @Test
    void URLのidが数字でなければ400になる() throws Exception {
        mockMvc.perform(delete("/api/tasks/abc")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }
}
