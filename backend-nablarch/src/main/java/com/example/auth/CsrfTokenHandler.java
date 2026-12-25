package com.example.auth;

import java.util.Set;

import com.example.token.CsrfTokenVerifier;

import nablarch.fw.ExecutionContext;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpRequestHandler;
import nablarch.fw.web.HttpResponse;

/** 別のサイトから勝手に送られたリクエストを防ぐため、Cookie とヘッダーの CSRF トークンが違えば 403 にする。 */
public class CsrfTokenHandler implements HttpRequestHandler {
    
    // フロントが送る名前なので、変えるときはフロントの csrf.ts も合わせる
    private static final String CSRF_TOKEN_HEADER = "X-XSRF-TOKEN";

    // データを変えないメソッドだけを書き、それ以外は必ず確かめる
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final CsrfTokenVerifier csrfTokenVerifier = new CsrfTokenVerifier();

    @Override
    public HttpResponse handle(HttpRequest request, ExecutionContext context) {
        if (!SAFE_METHODS.contains(request.getMethod())) {
            verifyCsrfToken(request);
        }

        return context.handleNext(request);
    }

    private void verifyCsrfToken(HttpRequest request) {
        String cookieToken = AuthCookieService.findCookieValue(request, AuthCookieService.CSRF_TOKEN_COOKIE);
        String headerToken = request.getHeader(CSRF_TOKEN_HEADER);

        if (!csrfTokenVerifier.matches(cookieToken, headerToken)) {
            throw new InvalidCsrfTokenException();
        }
    }
}
