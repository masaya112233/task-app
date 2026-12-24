package com.example.tasks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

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
