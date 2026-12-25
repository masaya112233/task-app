package com.example.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.example.auth.TestCsrf;
import com.example.auth.TestLogin;
import com.example.auth.TestTransaction;
import com.jayway.jsonpath.JsonPath;

import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.core.db.connection.AppDbConnection;
import nablarch.core.db.transaction.SimpleDbTransactionExecutor;
import nablarch.core.db.transaction.SimpleDbTransactionManager;
import nablarch.core.repository.SystemRepository;
import nablarch.fw.web.HttpResponse;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

@RestTest
class UserActionTest {

    RestTestSupport support;

    @Test
    void ユーザーを登録できること() {
        String sheetName = "ユーザーを登録できること";
        String password = "password123";

        HttpResponse response = postUser("new@example.com", password);

        support.assertStatusCode(sheetName, HttpResponse.Status.CREATED, response);
        support.assertTableEquals(sheetName);

        // パスワードやハッシュが、レスポンスに含まれていないこと
        Map<String, Object> created = JsonPath.read(response.getBodyString(), "$");
        assertEquals(Set.of("id", "email", "role"), created.keySet());

        // ハッシュは毎回変わるので Excel には書けない。元のパスワードと合うかで確かめる
        assertTrue(new BCryptPasswordEncoder().matches(password, findSavedPasswordHash()));
    }

    @Test
    void 登録済みのメールアドレスは登録できないこと() {
        String sheetName = "登録済みのメールアドレスは登録できないこと";

        HttpResponse response = postUser("user1@example.com", "password123");

        support.assertStatusCode(sheetName, HttpResponse.Status.CONFLICT, response);
        assertErrorMessage(sheetName, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void パスワードが短いと登録できないこと() {
        String sheetName = "パスワードが短いと登録できないこと";

        HttpResponse response = postUser("new@example.com", "1234567");

        support.assertStatusCode(sheetName, HttpResponse.Status.BAD_REQUEST, response);
        assertErrorMessage(sheetName, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void 管理者でなければ登録できないこと() {
        assertForbidden(postUserAs("USER", "new@example.com", "password123"));
    }

    @Test
    void JWTにroleがなければ登録できないこと() {
        assertForbidden(postUserAs(null, "new@example.com", "password123"));
    }

    private void assertForbidden(HttpResponse response) {
        support.assertStatusCode("403 になること", HttpResponse.Status.FORBIDDEN, response);
        assertEquals("{\"message\":\"この操作を行う権限がありません\"}", response.getBodyString());

        List<String> emails = TestTransaction.execute(() -> UniversalDao.findAll(User.class).stream()
                .map(User::getEmail)
                .toList());
        assertFalse(emails.contains("new@example.com"));
    }

    private HttpResponse postUser(String email, String password) {
        return postUserAs("ADMIN", email, password);
    }

    private HttpResponse postUserAs(String role, String email, String password) {
        return support.sendRequest(
                TestCsrf.withToken(TestLogin.withRole(1, role, support.post("/api/users")))
                        .setContentType(MediaType.APPLICATION_JSON)
                        .setBody(Map.of("email", email, "password", password)));
    }

    /** 返ってきたエラーメッセージを、Excel の expectedError と比べる。 */
    private void assertErrorMessage(String sheetName, HttpResponse response) {
        Map<String, String> error = JsonPath.read(response.getBodyString(), "$");
        assertEquals(support.getListMap(sheetName, "expectedError"), List.of(error));
    }

    /** DB に保存されたハッシュを読む。ユーザーが1件だけのときに使う。 */
    private String findSavedPasswordHash() {
        SimpleDbTransactionManager manager = SystemRepository.get("defaultDbTransactionManager");
        return new SimpleDbTransactionExecutor<String>(manager) {
            @Override
            public String execute(AppDbConnection connection) {
                return connection.prepareStatement("SELECT password_hash FROM users")
                        .retrieve()
                        .get(0)
                        .getString("password_hash");
            }
        }.doTransaction();
    }
}
