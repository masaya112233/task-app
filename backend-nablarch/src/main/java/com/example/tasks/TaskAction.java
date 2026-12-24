package com.example.tasks;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.example.auth.CurrentUser;

import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.fw.jaxrs.EntityResponse;
import nablarch.fw.web.HttpResponse;

@Path("/api/tasks")
public class TaskAction {

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<TaskResponse> getTasks() {
        return UniversalDao
                .findAllBySqlFile(Task.class, "FIND_BY_USER_ID", Map.of("userId", CurrentUser.getId()))
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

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
}
