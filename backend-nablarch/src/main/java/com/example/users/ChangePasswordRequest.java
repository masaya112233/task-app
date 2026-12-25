package com.example.users;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * パスワードを変更する API が受け取る JSON。
 * ログインしたままの端末をほかの人に使われても変更されないように、現在のパスワードも受け取る。
 */
public record ChangePasswordRequest(
    @NotBlank(message = "現在のパスワードを入力してください")
    String currentPassword,

    @NotBlank(message = "新しいパスワードを入力してください")
    @Size(min = 8, message = "新しいパスワードは8文字以上で入力してください")
    String newPassword) {

    /** 新しいパスワードが長すぎなければ true を返す。false なら、入力チェックのエラーになる。 */
    @AssertTrue(message = "新しいパスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isNewPasswordWithinByteLimit() {
        return PasswordPolicy.isWithinByteLimit(newPassword);
    }

    /** ログにパスワードが出ないようにする。 */
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=***, newPassword=***]";
    }
}