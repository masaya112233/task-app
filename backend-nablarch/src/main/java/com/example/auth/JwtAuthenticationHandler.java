package com.example.auth;

import java.util.Set;

import com.example.token.InvalidJwtException;
import com.example.token.JwtClaims;
import com.example.token.JwtService;

import nablarch.fw.ExecutionContext;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpRequestHandler;
import nablarch.fw.web.HttpResponse;

/**
 * Cookie の JWT を確かめ、ログインしていなければ 401 にする。
 * API ごとに書くと確認を忘れるおそれがあるので、すべての API の前に動くハンドラで確かめる。
 */
public class JwtAuthenticationHandler implements HttpRequestHandler{

    // 書き忘れた API が誰でも呼べる状態にならないように、ログイン不要のものだけを書く
    private static final Set<String> PUBLIC_APIS = Set.of(
        "POST /api/auth/login",
        "POST /api/auth/refresh",
        "GET /api/auth/csrf",
        "POST /api/auth/logout"
    );

    private JwtService jwtService;

    /** ログインが必要な API なら JWT を確かめ、ユーザーの情報を CurrentUser に入れてから次の処理に進む。 */
    @Override
    public HttpResponse handle(HttpRequest request, ExecutionContext context) {
        if (!isPublic(request)) {
            CurrentUser.set(verifyAccessToken(request));
        }

        return context.handleNext(request);
    }

    /**
     * ログインしていなくても呼べる API なら true を返す。
     * URL の書き方を変えてすり抜けられないように、メソッドと URL が完全に同じときだけ true にする。
     */
    private boolean isPublic(HttpRequest request) {
        return PUBLIC_APIS.contains(request.getMethod() + " " + request.getRequestPath());
    }

    /** Cookie の JWT を確かめ、中身を返す。正しくなければ 401 にする。 */
    private JwtClaims verifyAccessToken(HttpRequest request) {
        String token = AuthCookieService.findCookieValue(request, AuthCookieService.ACCESS_TOKEN_COOKIE);
        try {
            // token が null（Cookie がない）ときも、InvalidJwtException になる
            return jwtService.verify(token);
        } catch (InvalidJwtException ex) {
            throw new UnauthenticatedException();
        }
    }

    // 以下の setter は、Nablarch が XML に書かれた値を渡すために使う
    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }
}
