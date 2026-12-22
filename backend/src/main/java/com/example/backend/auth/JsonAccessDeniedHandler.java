package com.example.backend.auth;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    /**
     * 許可されていない操作のときに、403 と { message } の JSON を返す。
     * CSRF トークンが正しくないときと、権限が足りないときで、メッセージを分ける。
     */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        String message = accessDeniedException instanceof CsrfException
                ? "リクエストを確認できませんでした。画面を再読み込みしてください"
                : "この操作を行う権限がありません";

        JsonErrorWriter.write(response, HttpStatus.FORBIDDEN, message);
    }
}
