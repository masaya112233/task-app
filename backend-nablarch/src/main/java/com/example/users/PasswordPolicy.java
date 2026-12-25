package com.example.users;

import java.nio.charset.StandardCharsets;

/** パスワードの決まり。登録と変更で決まりがずれないように、1か所にまとめる。 */
final class PasswordPolicy {

    // BCrypt でハッシュ化できる長さの上限
    private static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /**
     * 長すぎなければ true を返す。
     * 日本語は1文字が3バイトほどになるので、文字数ではなくバイト数で調べる。
     * 空かどうかは @NotBlank が調べるので、null は true にする。
     */
    static boolean isWithinByteLimit(String password) {
        return password == null
                || password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}