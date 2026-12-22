package com.example.backend.users;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public class CreateUserRequestTest {
    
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
}
