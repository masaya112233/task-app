package com.example.backend.users;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class CreateUserRequestTest {

    // 入力チェックを実行する道具
    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    // 入力チェックを行い、エラーメッセージの一覧を返す（問題がなければ空の一覧）
    private List<String> validate(CreateUserRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .toList();
    }
    
    @Test
    void パスワードが72バイトなら長さのチェックを通る() {
        // 準備：半角72文字（72バイト）のパスワードを用意する
        CreateUserRequest request = new CreateUserRequest("taro@example.com", "a".repeat(72));

        // 実行：調べたいメソッドを呼ぶ
        boolean result = request.isPasswordWithinByteLimit();

        // 確認：true になるはず
        assertThat(result).isTrue();
    }

    @Test
    void パスワードが72バイトを超えると長さのチェックを通らない() {

        CreateUserRequest request = new CreateUserRequest("taro@example.com", "a".repeat(73));

        boolean result = request.isPasswordWithinByteLimit();

        assertThat(result).isFalse();
    }

    @Test
    void パスワードが日本語25文字で入力されると72バイトを超えて長さチェックを通らない() {

        CreateUserRequest request = new CreateUserRequest("taro@example.com", "あ".repeat(25));

        boolean result = request.isPasswordWithinByteLimit();

        assertThat(result).isFalse();
    }

    @Test
    void パスワードがnullであれば長さチェックを通る() {

        CreateUserRequest request = new CreateUserRequest("taro@example.com", null);

        boolean result = request.isPasswordWithinByteLimit();

        assertThat(result).isTrue();
    }

    @Test
    void 正しい入力ならエラーにならない() {
        CreateUserRequest request = new CreateUserRequest("taro@example.com", "password123");

        List<String> messages = validate(request);

        assertThat(messages).isEmpty();
    }

    // 同じテストを、値を変えて2回実行する
    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void メールアドレスが空欄ならエラーになる(String email) {
        CreateUserRequest request = new CreateUserRequest(email, "password123");

        List<String> messages = validate(request);

        assertThat(messages).contains("メールアドレスを入力してください");
    }

    @Test
    void メールアドレスの形式が正しくないときはエラーになる() {
        CreateUserRequest request = new CreateUserRequest("taroabc", "password123");

        List<String> messages = validate(request);

        assertThat(messages).containsExactly("メールアドレスの形式が正しくありません");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void パスワードが空欄ならエラーになる(String password) {
        CreateUserRequest request = new CreateUserRequest("taro@example.com", password);

        List<String> messages = validate(request);

        assertThat(messages).contains("パスワードを入力してください");
    }

    @Test
    void パスワードが7文字であるときエラーになる() {
        CreateUserRequest request = new CreateUserRequest("taro@example.com", "passwor");

        List<String> messages = validate(request);

        assertThat(messages).containsExactly("パスワードは8文字以上で入力してください");
    }

    @Test
    void パスワードが8文字であるときエラーにならない() {
        CreateUserRequest request = new CreateUserRequest("taro@example.com", "password");

        List<String> messages = validate(request);

        assertThat(messages).isEmpty();
    }

    @Test
    void パスワードが72文字を超えるときエラーになる() {
        CreateUserRequest request = new CreateUserRequest("taro@example.com", "a".repeat(73));

        List<String> messages = validate(request);

        assertThat(messages).containsExactly("パスワードが長すぎます（半角72文字以内で入力してください）");
    }

    @Test
    void toStringにパスワードが含まれていないこと() {
        CreateUserRequest request = new CreateUserRequest("taro@example.com", "password123");

        assertThat(request.toString()).doesNotContain("password123");
    }

    // 項目が送られてこなかったとき（null）
    @Test
    void メールアドレスとパスワードがnullならエラーになる() {
        assertThat(validate(new CreateUserRequest(null, null)))
                .containsExactlyInAnyOrder("メールアドレスを入力してください", "パスワードを入力してください");
    }

    // @ の前は64文字、ドメインは「.」で区切った1つが63文字まで、という決まりを守って長さを作る
    private String createEmail(int length) {
        String head = "a".repeat(64) + "@" + "b".repeat(63) + "." + "b".repeat(63) + ".";
        String tail = ".com";
        return head + "b".repeat(length - head.length() - tail.length()) + tail;
    }

    @Test
    void メールアドレスが254文字ならエラーにならない() {
        assertThat(validate(new CreateUserRequest(createEmail(254), "password123"))).isEmpty();
    }

    @Test
    void メールアドレスが255文字ならエラーになる() {
        assertThat(validate(new CreateUserRequest(createEmail(255), "password123")))
                .containsExactly("メールアドレスは254文字以内で入力してください");
    }
}
