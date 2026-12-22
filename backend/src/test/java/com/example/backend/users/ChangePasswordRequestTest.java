package com.example.backend.users;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class ChangePasswordRequestTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private List<String> validate(ChangePasswordRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void 現在のパスワードが空欄ならエラーになる(String currentPassword) {
        assertThat(validate(new ChangePasswordRequest(currentPassword, "newpassword")))
                .containsExactly("現在のパスワードを入力してください");
    }

    @Test
    void 現在のパスワードは短くてもエラーにならない() {
        // 長さを調べるのは新しいパスワードだけ。合っているかどうかは Service で確かめる
        assertThat(validate(new ChangePasswordRequest("a", "newpassword"))).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void 新しいパスワードが空欄ならエラーになる(String newPassword) {
        assertThat(validate(new ChangePasswordRequest("password123", newPassword)))
                .contains("新しいパスワードを入力してください");
    }

    @Test
    void 新しいパスワードが7文字ならエラーになる() {
        assertThat(validate(new ChangePasswordRequest("password123", "a".repeat(7))))
                .containsExactly("新しいパスワードは8文字以上で入力してください");
    }

    @Test
    void 新しいパスワードが8文字ならエラーにならない() {
        assertThat(validate(new ChangePasswordRequest("password123", "a".repeat(8)))).isEmpty();
    }

    @Test
    void 新しいパスワードが72バイトならエラーにならない() {
        assertThat(validate(new ChangePasswordRequest("password123", "a".repeat(72)))).isEmpty();
    }

    // 半角73文字（73バイト）と、日本語25文字（75バイト）
    @ParameterizedTest
    @ValueSource(strings = {
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        "あああああああああああああああああああああああああ"
    })
    void 新しいパスワードが72バイトを超えるとエラーになる(String newPassword) {
        assertThat(validate(new ChangePasswordRequest("password123", newPassword)))
                .containsExactly("新しいパスワードが長すぎます（半角72文字以内で入力してください）");
    }

    @Test
    void toStringにパスワードが含まれない() {
        assertThat(new ChangePasswordRequest("oldsecret1", "newsecret2").toString())
                .doesNotContain("oldsecret1", "newsecret2");
    }
}
