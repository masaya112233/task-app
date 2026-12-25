package com.example.users;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import nablarch.common.dao.UniversalDao;
import nablarch.core.db.connection.AppDbConnection;
import nablarch.core.db.transaction.SimpleDbTransactionExecutor;
import nablarch.core.db.transaction.SimpleDbTransactionManager;
import nablarch.core.log.Logger;
import nablarch.core.log.LoggerManager;
import nablarch.core.repository.initialization.Initializable;

/** ユーザー登録は管理者しかできないので、起動時に最初の管理者を作る。 */
public class AdminInitializer implements Initializable {

    private static final Logger LOGGER = LoggerManager.get(AdminInitializer.class);

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private SimpleDbTransactionManager transactionManager;
    private String email;
    private String password;

    @Override
    public void initialize() {
        if (isBlank(email) || isBlank(password)) {
            LOGGER.logInfo("ADMIN_EMAIL と ADMIN_PASSWORD がないので、管理者の作成を省きます");
            return;
        }

        // 起動時はハンドラが動かないので、DB の接続とトランザクションを自分で用意する
        new SimpleDbTransactionExecutor<Void>(transactionManager) {
            @Override
            public Void execute(AppDbConnection connection) {
                createAdminIfAbsent();
                return null;
            }
        }.doTransaction();
    }

    private void createAdminIfAbsent() {
        if (UniversalDao.exists(User.class, "FIND_BY_EMAIL", Map.of("email", email))) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        User admin = new User();
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN.name());
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        UniversalDao.insert(admin);

        LOGGER.logInfo("最初の管理者を作成しました");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public void setTransactionManager(SimpleDbTransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}