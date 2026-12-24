package com.example.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

import jakarta.ws.rs.core.MediaType;

import nablarch.fw.web.HttpResponse;
import nablarch.test.core.http.RestTestSupport;
import nablarch.test.junit5.extension.http.RestTest;

@RestTest
public class TaskActionTest {
    
    RestTestSupport support;

    @Test
    void 自分のタスクを新しい順に取得できること() {
        String sheetName = "自分のタスクを新しい順に取得できること";

        HttpResponse response = support.sendRequest(support.get("/api/tasks"));

        support.assertStatusCode(sheetName, HttpResponse.Status.OK, response);
        assertEquals(support.getListMap(sheetName, "expectedTasks"), toTextRows(response));
    }

    @Test
    void タスクを登録できること() {
        String sheetName = "タスクを登録できること";

        // 前後の空白が取り除かれて保存されることも確かめる
        HttpResponse response = postTask(Map.of("title", "  本を返す  "));

        support.assertStatusCode(sheetName, HttpResponse.Status.CREATED, response);
        support.assertTableEquals(sheetName);
    }

    @Test
    void タスク名が空なら登録できないこと() {
        String sheetName = "タスク名が空なら登録できないこと";

        HttpResponse response = postTask(Map.of("title", ""));

        support.assertStatusCode(sheetName, HttpResponse.Status.BAD_REQUEST, response);
        Map<String, String> error = JsonPath.read(response.getBodyString(), "$");
        assertEquals(support.getListMap(sheetName, "expectedError"), List.of(error));
        support.assertTableEquals(sheetName);
    }

    private HttpResponse postTask(Map<String, String> body) {
        return support.sendRequest(
                support.post("/api/tasks")
                        .setContentType(MediaType.APPLICATION_JSON)
                        .setBody(body));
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
