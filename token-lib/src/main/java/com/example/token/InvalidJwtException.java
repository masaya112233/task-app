package com.example.token;

/** JWT が正しくない（改ざん・期限切れなど）ことを表す例外。 */
public class InvalidJwtException extends RuntimeException {

    public InvalidJwtException(String message, Throwable cause) {
        super(message, cause);
    }
}