package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Test;

import nablarch.common.dao.NoDataException;
import nablarch.common.dao.UniversalDao;
import nablarch.core.db.connection.AppDbConnection;
import nablarch.core.db.transaction.SimpleDbTransactionExecutor;
import nablarch.core.db.transaction.SimpleDbTransactionManager;
import nablarch.core.repository.SystemRepository;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

/** RefreshToken と RefreshToken.sql が、DB と正しくつながっているかを確かめる。 */
@RestTest
class RefreshTokenTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    RestTestSupport support;

    @Test
    void 保存したトークンをハッシュ値で探せること() {
        inTransaction(() -> {
            insert("hash-a", NOW.plusSeconds(1));

            RefreshToken found = findValid("hash-a");

            assertEquals(101, found.getUserId());
            assertEquals("hash-a", found.getTokenHash());
            assertEquals(NOW.plusSeconds(1), found.getExpiresAt());
        });
    }

    @Test
    void 期限を過ぎたトークンは見つからないこと() {
        inTransaction(() -> {
            insert("hash-a", NOW);

            assertThrows(NoDataException.class, () -> findValid("hash-a"));
        });
    }

    @Test
    void 保存していないトークンは見つからないこと() {
        inTransaction(() -> {
            insert("hash-a", NOW.plusSeconds(1));

            assertThrows(NoDataException.class, () -> findValid("hash-b"));
        });
    }

    private void insert(String tokenHash, LocalDateTime expiresAt) {
        RefreshToken token = new RefreshToken();
        token.setUserId(101L);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(expiresAt);
        token.setCreatedAt(NOW);
        UniversalDao.insert(token);
    }

    private RefreshToken findValid(String tokenHash) {
        return UniversalDao.findBySqlFile(
                RefreshToken.class,
                "FIND_VALID_BY_TOKEN_HASH",
                Map.of("tokenHash", tokenHash, "now", NOW));
    }

    /** API を通さずに DB を使うので、自分でトランザクションを始める。 */
    private void inTransaction(Runnable action) {
        SimpleDbTransactionManager manager = SystemRepository.get("defaultDbTransactionManager");
        new SimpleDbTransactionExecutor<Void>(manager) {
            @Override
            public Void execute(AppDbConnection connection) {
                action.run();
                return null;
            }
        }.doTransaction();
    }
}
