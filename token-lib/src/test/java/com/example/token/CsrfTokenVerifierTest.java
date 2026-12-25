package com.example.token;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CsrfTokenVerifierTest {

    private final CsrfTokenVerifier verifier = new CsrfTokenVerifier();

    @Test
    void Cookieとヘッダーが同じならtrueになる() {
        assertTrue(verifier.matches("token-a", "token-a"));
    }

    @Test
    void Cookieとヘッダーが違えばfalseになる() {
        assertFalse(verifier.matches("token-a", "token-b"));
    }

    @Test
    void 片方がなければfalseになる() {
        assertFalse(verifier.matches("token-a", null));
        assertFalse(verifier.matches(null, "token-a"));
    }

    @Test
    void 両方ともなければfalseになる() {
        assertFalse(verifier.matches(null, null));
    }

    @Test
    void 両方とも空ならfalseになる() {
        assertFalse(verifier.matches("", ""));
        assertFalse(verifier.matches(" ", " "));
    }
}
