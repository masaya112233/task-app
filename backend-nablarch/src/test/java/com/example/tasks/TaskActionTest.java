package com.example.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.example.auth.TestCsrf;
import com.example.auth.TestLogin;
import com.jayway.jsonpath.JsonPath;

import jakarta.ws.rs.core.MediaType;

import nablarch.fw.web.HttpResponse;
import nablarch.fw.web.RestMockHttpRequest;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

@RestTest
public class TaskActionTest {
    
    RestTestSupport support;

    @Test
    void 自分のタスクを新しい順に取得できること() {
        String sheetName = "自分のタスクを新しい順に取得できること";

        HttpResponse response = send(support.get("/api/tasks"));

        support.assertStatusCode(sheetName, HttpResponse.Status.OK, response);
        assertEquals(support.getListMap(sheetName, "expectedTasks"), toTextRows(response));
    }

    @Test
    void タスクを登録できること() {
        String sheetName = "タスクを登録できること";

        // 前後の空白が取り除かれて保存されることも確かめる
        HttpResponse response = sendJson(support.post("/api/tasks"), Map.of("title", "  本を返す  "));

        support.assertStatusCode(sheetName, HttpResponse.Status.CREATED, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void タスク名が空なら登録できないこと() {
        String sheetName = "タスク名が空なら登録できないこと";

        HttpResponse response = sendJson(support.post("/api/tasks"), Map.of("title", ""));

        support.assertStatusCode(sheetName, HttpResponse.Status.BAD_REQUEST, response);
        assertErrorMessage(sheetName, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void タスクを編集できること() {
        String sheetName = "タスクを編集できること";

        HttpResponse response = sendJson(
                support.put("/api/tasks/101"), Map.of("title", "牛乳を2本買う", "done", true));

        support.assertStatusCode(sheetName, HttpResponse.Status.OK, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void ほかの人のタスクは編集できないこと() {
        String sheetName = "ほかの人のタスクは編集できないこと";

        HttpResponse response = sendJson(
                support.put("/api/tasks/104"), Map.of("title", "書き換え", "done", true));

        support.assertStatusCode(sheetName, HttpResponse.Status.NOT_FOUND, response);
        assertErrorMessage(sheetName, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void タスクを削除できること() {
        String sheetName = "タスクを削除できること";

        HttpResponse response = send(support.delete("/api/tasks/101"));

        support.assertStatusCode(sheetName, HttpResponse.Status.NO_CONTENT, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void ほかの人のタスクは削除できないこと() {
        String sheetName = "ほかの人のタスクは削除できないこと";

        HttpResponse response = send(support.delete("/api/tasks/104"));

        support.assertStatusCode(sheetName, HttpResponse.Status.NOT_FOUND, response);
        assertErrorMessage(sheetName, response);
        support.assertTableEquals(sheetName);
    }

    private HttpResponse sendJson(RestMockHttpRequest request, Map<String, Object> body) {
        return send(request.setContentType(MediaType.APPLICATION_JSON).setBody(body));
    }

    /** ユーザー1でログインした状態で送る。 */
    private HttpResponse send(RestMockHttpRequest request) {
        return support.sendRequest(TestCsrf.withToken(TestLogin.as(1, request)));
    }

    /** 返ってきたエラーメッセージを、Excel の expectedError と比べる。 */
    private void assertErrorMessage(String sheetName, HttpResponse response) {
        Map<String, String> error = JsonPath.read(response.getBodyString(), "$");
        assertEquals(support.getListMap(sheetName, "expectedError"), List.of(error));
    }

    /** Excel の値はすべて文字列なので、JSON の値も文字列にそろえる。 */
    private List<Map<String, String>> toTextRows(HttpResponse response) {
        List<Map<String, Object>> tasks = JsonPath.read(response.getBodyString(), "$");
        return tasks.stream()
                .map(task -> Map.of(
                        "id", String.valueOf(task.get("id")),
                        "title", String.valueOf(task.get("title")),
                        "done", String.valueOf(task.get("done"))))
                .toList();
    }
}
