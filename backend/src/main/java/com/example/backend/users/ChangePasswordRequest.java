package com.example.backend.users;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// パスワード変更のリクエスト。「確認」欄との一致はフロントで調べるので、ここでは受け取らない
public record ChangePasswordRequest(
    @NotBlank(message = "現在のパスワードを入力してください")
    String currentPassword,

    @NotBlank(message = "新しいパスワードを入力してください")
    @Size(min = 8, message = "新しいパスワードは8文字以上で入力してください")
    String newPassword) {

    // BCrypt は72バイトまでしか扱えないので、文字数ではなくバイト数で調べる（ユーザー登録と同じ）
    @AssertTrue(message = "新しいパスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isNewPasswordWithinByteLimit() {
        // null のときのメッセージは @NotBlank に任せる
        return newPassword == null || newPassword.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    // record が自動で作る toString はパスワードも表示するので、ログに出ないように隠す
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=***, newPassword=***]";
    }
}
