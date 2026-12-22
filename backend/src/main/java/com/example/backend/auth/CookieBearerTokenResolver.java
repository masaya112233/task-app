package com.example.backend.auth;

import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@Component
public class CookieBearerTokenResolver implements BearerTokenResolver {

    /**
     * リクエストの access_token という Cookie から JWT を取り出す。なければ null を返す。
     * ログインしていなくても呼べる API では、期限切れの JWT が残っていてもエラーにならないように、読まずに null を返す。
     */
    @Override
    public String resolve(HttpServletRequest request) {
        if (PublicUrls.contains(request.getRequestURI())) {
            return null;
        }

        Cookie cookie = WebUtils.getCookie(request, AuthCookieService.ACCESS_TOKEN_COOKIE);
        return cookie != null ? cookie.getValue() : null;
    }
}
