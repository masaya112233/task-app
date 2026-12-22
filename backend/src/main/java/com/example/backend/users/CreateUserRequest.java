package com.example.backend.users;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @NotBlank(message = "メールアドレスを入力してください")
    @Email(message = "メールアドレスの形式が正しくありません")
    @Size(max = 254, message = "メールアドレスは254文字以内で入力してください")
    String email,

    @NotBlank(message = "パスワードを入力してください")
    @Size(min = 8, message = "パスワードは8文字以上で入力してください")
    String password) {

    /**
     * パスワードが72バイト以内なら true を返す。
     * BCrypt は72バイトまでしか扱えず、日本語は1文字が3バイトほどになるので、文字数ではなくバイト数で調べる。
     * null のときのエラーは @NotBlank に任せる。
     */
    @AssertTrue(message = "パスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isPasswordWithinByteLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    /** ログにパスワードが出ないように、*** に置き換えて表示する。 */
    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", password=***]";
    }
}
