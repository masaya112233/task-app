package com.example.backend.tasks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.users.Role;
import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

@SpringBootTest        // アプリ全体を起動する（DB にもつながる）
@AutoConfigureMockMvc  // MockMvc を使えるようにする
@Transactional         // テストが終わるたびに、DB の変更を取り消す
public class TaskFlowTest {
    
    @Autowired
    private MockMvc mockMvc;

    // すべて本物
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // SQL を直接実行する道具
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // JPA が覚えている内容を DB に送ったり（flush）、忘れさせたり（clear）する道具
    @Autowired
    private EntityManager entityManager;

    private User taro;
    private User hanako;

    // 各テストの前に毎回実行される
    @BeforeEach
    void ユーザーを2人用意する() {
        String hash = passwordEncoder.encode("password123");
        taro = userRepository.save(new User("taro@test.example.com", hash, Role.USER));
        hanako = userRepository.save(new User("hanako@test.example.com", hash, Role.USER));
    }

    // 本物のログイン API を呼び、受け取った Cookie を返す
    private Cookie login(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "password123"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("access_token");
    }

    @Test
    void 他の人のタスクは探しても見つからない() {
        Task task = taskRepository.save(new Task(taro, "太郎のタスク"));

        assertThat(taskRepository.findByIdAndUserId(task.getId(), taro.getId())).isPresent();
        assertThat(taskRepository.findByIdAndUserId(task.getId(), hanako.getId())).isEmpty();
    }

    @Test
    void ログインして作成したタスクが一覧に出る() throws Exception {
        Cookie cookie = login("taro@test.example.com");

        mockMvc.perform(post("/api/tasks")
                        .cookie(cookie)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "買い物"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/tasks").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("買い物"));
    }

    @Test
    void 一覧には自分のタスクだけが出る() throws Exception {
        taskRepository.save(new Task(taro, "太郎のタスク"));
        taskRepository.save(new Task(hanako, "花子のタスク"));

        mockMvc.perform(get("/api/tasks").cookie(login("taro@test.example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("太郎のタスク"));
    }

    @Test
    void 他の人のタスクは編集できない() throws Exception {
        Task task = taskRepository.save(new Task(taro, "太郎のタスク"));

        // 花子でログインして、太郎のタスクを書き換えようとする
        mockMvc.perform(put("/api/tasks/" + task.getId())
                        .cookie(login("hanako@test.example.com"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "書き換え", "done": true}
                                """))
                .andExpect(status().isNotFound());

        // 太郎のタスクは元のまま
        assertThat(task.getTitle()).isEqualTo("太郎のタスク");
        assertThat(task.isDone()).isFalse();
    }

    @Test
    void 自分のタスクを削除するとDBからなくなる() throws Exception {
        Task task = taskRepository.save(new Task(taro, "太郎のタスク"));

        mockMvc.perform(delete("/api/tasks/" + task.getId())
                        .cookie(login("taro@test.example.com"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(taskRepository.findById(task.getId())).isEmpty();
    }

    @Test
    void パスワードが違うとログインできない() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "taro@test.example.com", "password": "wrongpassword"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 編集した内容がDBに保存される() throws Exception {
        Task task = taskRepository.save(new Task(taro, "古いタイトル"));

        mockMvc.perform(put("/api/tasks/" + task.getId())
                        .cookie(login("taro@test.example.com"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "新しいタイトル", "done": true}
                                """))
                .andExpect(status().isOk());

        // JPA が覚えている内容を DB に送ってから忘れさせ、DB から読み直す
        entityManager.flush();
        entityManager.clear();
        Task saved = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(saved.getTitle()).isEqualTo("新しいタイトル");
        assertThat(saved.isDone()).isTrue();
    }

    @Test
    void 他の人のタスクは削除できない() throws Exception {
        Task task = taskRepository.save(new Task(taro, "太郎のタスク"));

        mockMvc.perform(delete("/api/tasks/" + task.getId())
                        .cookie(login("hanako@test.example.com"))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        assertThat(taskRepository.findById(task.getId())).isPresent();
    }

    @Test
    void 一覧は作成日時の新しい順に並ぶ() throws Exception {
        Task oldest = taskRepository.save(new Task(taro, "一番古い"));
        Task newest = taskRepository.save(new Task(taro, "一番新しい"));
        Task middle = taskRepository.save(new Task(taro, "真ん中"));
        entityManager.flush();
        // 作成日時は自動で入るので、SQL で書き換えて差をつける（保存した順とは違う順番にする）
        String sql = "UPDATE tasks SET created_at = SYSTIMESTAMP - NUMTODSINTERVAL(?, 'HOUR') WHERE id = ?";
        jdbcTemplate.update(sql, 3, oldest.getId());
        jdbcTemplate.update(sql, 1, newest.getId());
        jdbcTemplate.update(sql, 2, middle.getId());
        entityManager.clear();

        mockMvc.perform(get("/api/tasks").cookie(login("taro@test.example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("一番新しい"))
                .andExpect(jsonPath("$[1].title").value("真ん中"))
                .andExpect(jsonPath("$[2].title").value("一番古い"));
    }
}
