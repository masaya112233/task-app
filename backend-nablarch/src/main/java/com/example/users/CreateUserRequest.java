package com.example.users;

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

    @AssertTrue(message = "パスワードが長すぎます（半角72文字以内で入力してください）")
    public boolean isPasswordWithinByteLimit() {
        return PasswordPolicy.isWithinByteLimit(password);
    }

    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", password=***]";
    }
}
