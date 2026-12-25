package com.example.common;

/** エラーのときに返す JSON。フロントは message をそのまま画面に表示する。 */
public record ErrorResponse(String message) {
}
