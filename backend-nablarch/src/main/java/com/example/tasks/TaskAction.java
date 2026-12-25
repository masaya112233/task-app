package com.example.tasks;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.example.auth.CurrentUser;

import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.common.dao.NoDataException;
import nablarch.fw.jaxrs.JaxRsHttpRequest;
import nablarch.fw.jaxrs.EntityResponse;
import nablarch.fw.web.HttpResponse;

/**
 * タスクの一覧・追加・編集・削除の API。
 * どの処理もログイン中のユーザーの ID を条件に使い、ほかの人のタスクを見たり変えたりできないようにする。
 */
@Path("/api/tasks")
public class TaskAction {

    /** 自分のタスクを、新しい順に返す。 */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<TaskResponse> getTasks() {
        return UniversalDao
                .findAllBySqlFile(Task.class, "FIND_BY_USER_ID", Map.of("userId", CurrentUser.getId()))
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    /**
     * タスクを追加し、201 と追加したタスクを返す。
     * ID は DB が決めるので、画面で使えるように、追加した後のタスクを返す。
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Valid
    public EntityResponse<TaskResponse> createTask(CreateTaskRequest request) {
        LocalDateTime now = LocalDateTime.now();

        Task task = new Task();
        task.setUserId(CurrentUser.getId());
        task.setTitle(request.title().trim());
        task.setDone(false);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        UniversalDao.insert(task);

        EntityResponse<TaskResponse> response = new EntityResponse<>();
        response.setStatusCode(HttpResponse.Status.CREATED.getStatusCode());
        response.setEntity(TaskResponse.from(task));
        return response;
    }

    /**
     * 自分のタスクの名前と完了状態を書き換え、書き換えた後のタスクを返す。
     * URL の id は 18 桁までの数字に限る。それより長いと、Long に入りきらないことがあるため。
     */
    @PUT
    @Path("/{id : \\d{1,18}}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Valid
    public TaskResponse updateTask(UpdateTaskRequest request, JaxRsHttpRequest httpRequest) {
        Task task = findMyTask(httpRequest);
        task.setTitle(request.title().trim());
        task.setDone(request.done());
        task.setUpdatedAt(LocalDateTime.now());
        UniversalDao.update(task);

        return TaskResponse.from(task);
    }

    /** 自分のタスクを削除する。返すものがないので 204 になる。 */
    @DELETE
    @Path("/{id : \\d{1,18}}")
    public void deleteTask(JaxRsHttpRequest httpRequest) {
        UniversalDao.delete(findMyTask(httpRequest));
    }

    /**
     * URL の id のタスクを、自分のタスクの中から探す。
     * ほかの人のタスクがあることを知られないように、存在しないときと同じ 404 にする。
     */
    private Task findMyTask(JaxRsHttpRequest httpRequest) {
        Long id = Long.valueOf(httpRequest.getPathParam("id"));
        try {
            return UniversalDao.findBySqlFile(
                    Task.class,
                    "FIND_BY_ID_AND_USER_ID",
                    Map.of("id", id, "userId", CurrentUser.getId()));
        } catch (NoDataException ex) {
            throw new TaskNotFoundException();
        }
    }
}
