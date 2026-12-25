package com.example.token;

/**
 * JWT に入れる情報。
 *
 * @param role 権限。指定しないときは null
 */
public record JwtClaims(long userId, String role) {

    /** role を指定しないときに使う。 */
    public JwtClaims(long userId) {
        this(userId, null);
    }
}
