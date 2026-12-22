package com.example.backend.users;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
    @NotBlank(message = "現在のパスワードを入力してください")
    String currentPassword,

    @NotBlank(message = "新しいパスワードを入力してください")
    @Size(min = 8, message = "新しいパスワードは8文字以上で入力してください")
    String newPassword) {

    /**
     * 新しいパスワードが72バイト以内なら true を返す。
     * BCrypt は72バイトまでしか扱えず、日本語は1文字が3バイトほどになるので、文字数ではなくバイト数で調べる。
     * null のときのエラーは @NotBlank に任せる。
     */
    @AssertTrue(message = "新しいパスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isNewPasswordWithinByteLimit() {
        return newPassword == null || newPassword.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    /** ログにパスワードが出ないように、*** に置き換えて表示する。 */
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=***, newPassword=***]";
    }
}
