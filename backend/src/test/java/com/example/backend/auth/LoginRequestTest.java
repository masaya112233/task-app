package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class LoginRequestTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private List<String> validate(LoginRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }

    @Test
    void 両方入力されていればエラーにならない() {
        assertThat(validate(new LoginRequest("taro@example.com", "password123"))).isEmpty();
    }

    // @NullSource を付けると、null（項目が送られてこなかったとき）でも実行する
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void メールアドレスが空欄ならエラーになる(String email) {
        assertThat(validate(new LoginRequest(email, "password123")))
                .containsExactly("メールアドレスを入力してください");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void パスワードが空欄ならエラーになる(String password) {
        assertThat(validate(new LoginRequest("taro@example.com", password)))
                .containsExactly("パスワードを入力してください");
    }

    @Test
    void toStringにパスワードが含まれない() {
        assertThat(new LoginRequest("taro@example.com", "password123").toString())
                .contains("taro@example.com")
                .doesNotContain("password123");
    }
}
