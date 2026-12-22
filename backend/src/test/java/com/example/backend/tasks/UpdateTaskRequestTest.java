package com.example.backend.tasks;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class UpdateTaskRequestTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private List<String> validate(UpdateTaskRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void 完了状態はtrueでもfalseでもエラーにならない(boolean done) {
        assertThat(validate(new UpdateTaskRequest("買い物", done))).isEmpty();
    }

    @Test
    void 完了状態が送られてこなければエラーになる() {
        assertThat(validate(new UpdateTaskRequest("買い物", null)))
                .containsExactly("完了状態を指定してください");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void タスク名が空欄ならエラーになる(String title) {
        assertThat(validate(new UpdateTaskRequest(title, true)))
                .containsExactly("タスク名を入力してください");
    }

    @Test
    void タスク名が200文字ならエラーにならない() {
        assertThat(validate(new UpdateTaskRequest("あ".repeat(200), true))).isEmpty();
    }

    @Test
    void タスク名が201文字ならエラーになる() {
        assertThat(validate(new UpdateTaskRequest("あ".repeat(201), true)))
                .containsExactly("タスク名は200文字以内で入力してください");
    }
}
