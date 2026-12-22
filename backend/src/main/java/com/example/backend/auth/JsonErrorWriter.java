package com.example.backend.auth;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import jakarta.servlet.http.HttpServletResponse;

final class JsonErrorWriter {

    private JsonErrorWriter() {
    }

    /**
     * 指定したステータスと、{ message } の形の JSON をレスポンスに書き込む。
     * 日本語が文字化けしないように、書き込む前に UTF-8 を指定する。
     */
    static void write(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
