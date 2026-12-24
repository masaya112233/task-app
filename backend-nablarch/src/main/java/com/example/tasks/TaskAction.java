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

    @DELETE
    @Path("/{id : \\d{1,18}}")
    public void deleteTask(JaxRsHttpRequest httpRequest) {
        UniversalDao.delete(findMyTask(httpRequest));
    }

    /** URL の id のタスクを探す。ほかの人のタスクは、存在しないときと同じ扱いにする。 */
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
