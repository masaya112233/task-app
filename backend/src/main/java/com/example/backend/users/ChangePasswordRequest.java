package com.example.backend.users;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
    @NotBlank(message = "現在のパスワードを入力してください")
    String currentPassword,

    @NotBlank(message = "新しいパスワードを入力してください")
    @Size(min = 8, message = "新しいパスワードは8文字以上で入力してください")
    String newPassword) {

    /** 新しいパスワードが長すぎなければ true を返す。false なら入力チェックのエラーになる。 */
    @AssertTrue(message = "新しいパスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isNewPasswordWithinByteLimit() {
        return PasswordPolicy.isWithinByteLimit(newPassword);
    }

    /** ログにパスワードが出ないように、*** に置き換えて表示する。 */
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=***, newPassword=***]";
    }
}
