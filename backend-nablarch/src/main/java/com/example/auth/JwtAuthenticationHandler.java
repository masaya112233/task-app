package com.example.auth;

import java.util.Set;

import com.example.token.InvalidJwtException;
import com.example.token.JwtClaims;
import com.example.token.JwtService;

import nablarch.core.ThreadContext;
import nablarch.fw.ExecutionContext;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpRequestHandler;
import nablarch.fw.web.HttpResponse;

/** Cookie の JWT を確かめ、ログインしていなければ 401 にする。 */
public class JwtAuthenticationHandler implements HttpRequestHandler{

    // 書き忘れた API が誰でも呼べる状態にならないように、ログイン不要のものだけを書く
    private static final Set<String> PUBLIC_APIS = Set.of(
        "POST /api/auth/login",
        "POST /api/auth/refresh",
        "GET /api/auth/csrf",
        "POST /api/auth/logout"
    );

    private JwtService jwtService;

    @Override
    public HttpResponse handle(HttpRequest request, ExecutionContext context) {
        if (!isPublic(request)) {
            JwtClaims claims = verifyAccessToken(request);
            ThreadContext.setUserId(String.valueOf(claims.userId()));
        }

        return context.handleNext(request);
    }

    private boolean isPublic(HttpRequest request) {
        return PUBLIC_APIS.contains(request.getMethod() + " " + request.getRequestPath());
    }

    private JwtClaims verifyAccessToken(HttpRequest request) {
        String token = AuthCookieService.findCookieValue(request, AuthCookieService.ACCESS_TOKEN_COOKIE);
        try {
            // token が null（Cookie がない）ときも、InvalidJwtException になる
            return jwtService.verify(token);
        } catch (InvalidJwtException ex) {
            throw new UnauthenticatedException();
        }
    }

    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }
}
