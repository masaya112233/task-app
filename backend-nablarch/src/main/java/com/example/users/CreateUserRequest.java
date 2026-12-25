package com.example.users;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * ユーザーを登録する API が受け取る JSON。
 * 権限は受け取らない。この API で管理者を増やせないようにするため。
 */
public record CreateUserRequest(
    @NotBlank(message = "メールアドレスを入力してください")
    @Email(message = "メールアドレスの形式が正しくありません")
    @Size(max = 254, message = "メールアドレスは254文字以内で入力してください")
    String email,

    @NotBlank(message = "パスワードを入力してください")
    @Size(min = 8, message = "パスワードは8文字以上で入力してください")
    String password) {

    /** パスワードが長すぎなければ true を返す。false なら、入力チェックのエラーになる。 */
    @AssertTrue(message = "パスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isPasswordWithinByteLimit() {
        return PasswordPolicy.isWithinByteLimit(password);
    }

    /** ログにパスワードが出ないようにする。 */
    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", password=***]";
    }
}
