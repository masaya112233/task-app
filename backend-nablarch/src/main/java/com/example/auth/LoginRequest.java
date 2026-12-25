package com.example.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * ログインの API が受け取る JSON。
 * 文字数などの決まりは登録のときに調べるので、ここでは空かどうかだけを調べる。
 */
public record LoginRequest(
    @NotBlank(message = "メールアドレスを入力してください")
    String email,

    @NotBlank(message = "パスワードを入力してください")
    String password) {

    /** ログにパスワードが出ないように、*** に置き換えて表示する。 */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}