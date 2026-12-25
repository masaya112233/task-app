package com.example.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import nablarch.fw.web.HttpResponse;
import nablarch.fw.web.RestMockHttpRequest;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

/** 通ったことは、データを変えずに 204 を返すログアウトの API で確かめる。 */
@RestTest
class CsrfTokenHandlerTest {

    RestTestSupport support;

    @Test
    void Cookieとヘッダーの値が同じなら通ること() {
        HttpResponse response = support.sendRequest(logoutRequest("XSRF-TOKEN=token-a", "token-a"));

        support.assertStatusCode("204 になること", HttpResponse.Status.NO_CONTENT, response);
    }

    @Test
    void ヘッダーがなければ403になること() {
        assertForbidden(logoutRequest("XSRF-TOKEN=token-a", null));
    }

    @Test
    void Cookieがなければ403になること() {
        assertForbidden(logoutRequest(null, "token-a"));
    }

    @Test
    void Cookieとヘッダーの値が違えば403になること() {
        assertForbidden(logoutRequest("XSRF-TOKEN=token-a", "token-b"));
    }

    @Test
    void 両方とも空なら403になること() {
        assertForbidden(logoutRequest("XSRF-TOKEN=", ""));
    }

    @Test
    void ログインしていてもトークンがなければPOSTもPUTもDELETEも403になること() {
        assertForbidden(TestLogin.as(1, support.post("/api/tasks")));
        assertForbidden(TestLogin.as(1, support.put("/api/tasks/101")));
        assertForbidden(TestLogin.as(1, support.delete("/api/tasks/101")));
    }

    private RestMockHttpRequest logoutRequest(String cookie, String header) {
        RestMockHttpRequest request = support.post("/api/auth/logout");
        if (cookie != null) {
            request.getHeaderMap().put("Cookie", cookie);
        }
        if (header != null) {
            request.getHeaderMap().put("X-XSRF-TOKEN", header);
        }
        return request;
    }

    private void assertForbidden(RestMockHttpRequest request) {
        HttpResponse response = support.sendRequest(request);

        support.assertStatusCode("403 になること", HttpResponse.Status.FORBIDDEN, response);
        assertEquals(
                "{\"message\":\"リクエストを確認できませんでした。画面を再読み込みしてください\"}",
                response.getBodyString());
    }
}
