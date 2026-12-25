package com.example.auth;

import java.util.Set;

import com.example.token.CsrfTokenVerifier;

import nablarch.fw.ExecutionContext;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpRequestHandler;
import nablarch.fw.web.HttpResponse;

/**
 * データを変えるリクエストの CSRF トークンを確かめ、正しくなければ 403 にする。
 * Cookie はブラウザが自動で送るので、Cookie だけでは、別のサイトから勝手に送られたリクエストと見分けられない。
 * 別のサイトからは Cookie の値を読めず、同じ値をヘッダーに入れられないことを利用して見分ける。
 */
public class CsrfTokenHandler implements HttpRequestHandler {
    
    // フロントが送る名前なので、変えるときはフロントの csrf.ts も合わせる
    private static final String CSRF_TOKEN_HEADER = "X-XSRF-TOKEN";

    // データを変えないメソッドだけを書き、それ以外は必ず確かめる
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final CsrfTokenVerifier csrfTokenVerifier = new CsrfTokenVerifier();

    /** データを変えるリクエストだけ CSRF トークンを確かめ、問題がなければ次の処理に進む。 */
    @Override
    public HttpResponse handle(HttpRequest request, ExecutionContext context) {
        if (!SAFE_METHODS.contains(request.getMethod())) {
            verifyCsrfToken(request);
        }

        return context.handleNext(request);
    }

    /** Cookie とヘッダーのトークンを比べ、違うときや、どちらかがないときは 403 にする。 */
    private void verifyCsrfToken(HttpRequest request) {
        String cookieToken = AuthCookieService.findCookieValue(request, AuthCookieService.CSRF_TOKEN_COOKIE);
        String headerToken = request.getHeader(CSRF_TOKEN_HEADER);

        if (!csrfTokenVerifier.matches(cookieToken, headerToken)) {
            throw new InvalidCsrfTokenException();
        }
    }
}
