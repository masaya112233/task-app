package com.example.backend.auth;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 403 Forbidden（その操作は許可されていない）を、401 と同じ { message } の JSON で返す部品
@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {
    
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        // CSRF トークンがない・合わないときと、それ以外（権限が足りないなど）でメッセージを分ける
        String message = accessDeniedException instanceof CsrfException
                ? "リクエストを確認できませんでした。画面を再読み込みしてください"
                : "この操作を行う権限がありません";

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        // 日本語が文字化けしないように UTF-8 を指定する（getWriter より前に書く）
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
