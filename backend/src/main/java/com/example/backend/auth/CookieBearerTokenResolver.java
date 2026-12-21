package com.example.backend.auth;

import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@Component
public class CookieBearerTokenResolver implements BearerTokenResolver{

    @Override
    public String resolve(HttpServletRequest request) {
        // ログイン API とトークン作り直し API では JWT を読まない
        // （古い・壊れた・期限切れの Cookie が残っていても呼べるように）
        String uri = request.getRequestURI();
        if ("/api/auth/login".equals(uri) || "/api/auth/refresh".equals(uri)) {
            return null;
        }

        Cookie cookie = WebUtils.getCookie(request, AuthCookieService.ACCESS_TOKEN_COOKIE);
        // Cookie がなければ null（＝トークンなし）を返す
        return cookie != null ? cookie.getValue() : null;
    }
}
