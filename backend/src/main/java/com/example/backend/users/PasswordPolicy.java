package com.example.backend.users;

import java.nio.charset.StandardCharsets;

final class PasswordPolicy {

    private static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /**
     * パスワードが72バイト以内なら true を返す。ユーザー登録とパスワード変更で使う。
     * BCrypt は72バイトまでしか扱えず、日本語は1文字が3バイトほどになるので、文字数ではなくバイト数で調べる。
     * null のときのエラーは @NotBlank に任せるので、true を返す。
     */
    static boolean isWithinByteLimit(String password) {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
