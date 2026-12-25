package com.example.token;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * トークンを、DB に保存するためのハッシュ値に変える。
 * トークンはパスワードと違って長いランダムな値で、総当たりされる心配がないので、BCrypt ではなく速い SHA-256 を使う。
 */
public class TokenHasher {

    /** SHA-256 のハッシュ値を、16進数の文字列（64文字）で返す。 */
    public String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 はどの Java にも必ず入っているので、ここには来ない
            throw new IllegalStateException("SHA-256 が使えません", e);
        }
    }
}
