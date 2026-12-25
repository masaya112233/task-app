package com.example.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.example.auth.TestTransaction;

import nablarch.common.dao.UniversalDao;
import nablarch.core.repository.SystemRepository;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

/** 準備データのユーザーは、一般ユーザーの user1@example.com だけ。 */
@RestTest
class AdminInitializerTest {

    RestTestSupport support;

    @Test
    void 管理者がいなければ作られること() {
        createInitializer("admin@example.com", "adminpassword").initialize();

        User admin = findUser("admin@example.com");
        assertEquals("ADMIN", admin.getRole());
        assertTrue(new BCryptPasswordEncoder().matches("adminpassword", admin.getPasswordHash()));
    }

    @Test
    void すでにいれば何も変わらないこと() {
        createInitializer("admin@example.com", "adminpassword").initialize();
        String passwordHash = findUser("admin@example.com").getPasswordHash();

        createInitializer("admin@example.com", "anotherpassword").initialize();

        assertEquals(2, findUsers().size());
        assertEquals(passwordHash, findUser("admin@example.com").getPasswordHash());
    }

    @Test
    void 設定がなければ作られないこと() {
        createInitializer("", "adminpassword").initialize();
        createInitializer("admin@example.com", "").initialize();

        assertEquals(1, findUsers().size());
    }

    private AdminInitializer createInitializer(String email, String password) {
        AdminInitializer initializer = new AdminInitializer();
        initializer.setTransactionManager(SystemRepository.get("defaultDbTransactionManager"));
        initializer.setEmail(email);
        initializer.setPassword(password);
        return initializer;
    }

    private User findUser(String email) {
        return findUsers().stream()
                .filter(user -> email.equals(user.getEmail()))
                .findFirst()
                .orElseThrow();
    }

    private List<User> findUsers() {
        return TestTransaction.execute(() -> List.copyOf(UniversalDao.findAll(User.class)));
    }
}
