package com.example.token;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RandomTokenGeneratorTest {

    private final RandomTokenGenerator generator = new RandomTokenGenerator();

    @Test
    void Cookieに入れられる文字だけの43文字になる() {
        String token = generator.generate();

        assertTrue(token.matches("[A-Za-z0-9_-]{43}"), token);
    }

    @Test
    void 作るたびに違う値になる() {
        assertNotEquals(generator.generate(), generator.generate());
    }
}