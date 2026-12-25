package com.example.token;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * 推測できないランダムなトークンを作る。
 * 普通の Random は次の値を予測できるので、セキュリティ用の SecureRandom を使う。
 */
public class RandomTokenGenerator {
    
    // 32 バイト（256 ビット）あれば、総当たりで当てられる心配はない
    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    /** Cookie にそのまま入れられる文字だけのトークンを作る。 */
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
