package com.example.auth;

import nablarch.fw.web.RestMockHttpRequest;

/** テストのリクエストに、正しい CSRF トークンを付ける。 */
public final class TestCsrf {

    private static final String TOKEN = "test-csrf-token";

    private TestCsrf() {
    }

    /** すでに Cookie があれば、その後ろに足す。ほかの Cookie を付けた後に呼ぶ。 */
    public static RestMockHttpRequest withToken(RestMockHttpRequest request) {
        request.getHeaderMap().merge("Cookie", "XSRF-TOKEN=" + TOKEN, (current, added) -> current + "; " + added);
        request.getHeaderMap().put("X-XSRF-TOKEN", TOKEN);
        return request;
    }
}
