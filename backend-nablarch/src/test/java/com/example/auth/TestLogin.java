package com.example.auth;

import com.example.token.JwtClaims;
import com.example.token.JwtService;

import nablarch.core.repository.SystemRepository;
import nablarch.fw.web.RestMockHttpRequest;

/** テストのリクエストを、ログインした状態にする。 */
public final class TestLogin {

    private TestLogin() {
    }

    public static RestMockHttpRequest as(long userId, RestMockHttpRequest request) {
        return withRole(userId, "USER", request);
    }

    /** role が null なら、role の入っていない JWT になる。 */
    public static RestMockHttpRequest withRole(long userId, String role, RestMockHttpRequest request) {
        JwtService jwtService = SystemRepository.get("jwtService");
        return withToken(jwtService.create(new JwtClaims(userId, role)), request);
    }

    /** RestMockHttpRequest の setCookie は値を { } で囲んで送ってしまうので、ヘッダーに直接書く。 */
    public static RestMockHttpRequest withToken(String token, RestMockHttpRequest request) {
        request.getHeaderMap().put("Cookie", "access_token=" + token);
        return request;
    }
}
