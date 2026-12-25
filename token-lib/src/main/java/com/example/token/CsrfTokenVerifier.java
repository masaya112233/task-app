package com.example.token;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * CSRF 対策として、Cookie とヘッダーのトークンが同じか確かめる。
 * 2つを比べるだけで確かめられるので、トークンをサーバーに保存しておく必要がない。
 */
public class CsrfTokenVerifier {

    /** 両方に値があり、同じなら true を返す。 */
    public boolean matches(String cookieToken, String headerToken) {
        // 両方とも空のときに「同じ」と判定しないように、先に調べる
        if (cookieToken == null || cookieToken.isBlank() || headerToken == null) {
            return false;
        }

        // equals と違い、何文字目まで合っていたかが処理時間から推測されにくい
        return MessageDigest.isEqual(
                cookieToken.getBytes(StandardCharsets.UTF_8),
                headerToken.getBytes(StandardCharsets.UTF_8));
    }
}