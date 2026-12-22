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

public class CreateTaskRequestTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private List<String> validate(CreateTaskRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void タスク名が空欄ならエラーになる(String title) {
        assertThat(validate(new CreateTaskRequest(title)))
                .containsExactly("タスク名を入力してください");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 200})
    void タスク名が1文字から200文字ならエラーにならない(int length) {
        assertThat(validate(new CreateTaskRequest("あ".repeat(length)))).isEmpty();
    }

    @Test
    void タスク名が201文字ならエラーになる() {
        assertThat(validate(new CreateTaskRequest("あ".repeat(201))))
                .containsExactly("タスク名は200文字以内で入力してください");
    }
}
