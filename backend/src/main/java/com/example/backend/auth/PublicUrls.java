package com.example.backend.auth;

import java.util.List;

final class PublicUrls {

    static final List<String> GET_URLS = List.of("/api/auth/csrf");

    static final List<String> POST_URLS = List.of(
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/logout");

    private PublicUrls() {
    }

    /** ログインしていなくても呼べる URL なら true を返す。 */
    static boolean contains(String url) {
        return GET_URLS.contains(url) || POST_URLS.contains(url);
    }
}
