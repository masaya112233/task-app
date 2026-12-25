package com.example.token;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class TokenHasherTest {

    private final TokenHasher hasher = new TokenHasher();

    @Test
    void SHA256のハッシュ値を16進数で返す() {
        // "abc" の SHA-256 として広く知られている値
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                hasher.hash("abc"));
    }

    @Test
    void 違うトークンなら違うハッシュ値になる() {
        assertNotEquals(hasher.hash("token-a"), hasher.hash("token-b"));
    }
}