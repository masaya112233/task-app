package com.example.token;

/**
 * JWT が正しくない（改ざん・期限切れなど）ことを表す例外。
 * 使う側が java-jwt の例外を知らなくても済むように、このライブラリの例外に置き換える。
 */
public class InvalidJwtException extends RuntimeException {

    public InvalidJwtException(String message, Throwable cause) {
        super(message, cause);
    }
}