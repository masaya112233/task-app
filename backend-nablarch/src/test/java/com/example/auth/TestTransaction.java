package com.example.auth;

import java.util.function.Supplier;

import nablarch.core.db.connection.AppDbConnection;
import nablarch.core.db.transaction.SimpleDbTransactionExecutor;
import nablarch.core.db.transaction.SimpleDbTransactionManager;
import nablarch.core.repository.SystemRepository;

/** テストから、API を通さずに UniversalDao を使えるようにする。 */
public final class TestTransaction {

    private TestTransaction() {
    }

    public static <T> T execute(Supplier<T> action) {
        SimpleDbTransactionManager manager = SystemRepository.get("defaultDbTransactionManager");
        return new SimpleDbTransactionExecutor<T>(manager) {
            @Override
            public T execute(AppDbConnection connection) {
                return action.get();
            }
        }.doTransaction();
    }

    public static void run(Runnable action) {
        execute(() -> {
            action.run();
            return null;
        });
    }
}
