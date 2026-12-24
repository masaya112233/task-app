package com.example.tasks;

import java.util.List;
import java.util.Map;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;

@Path("/api/tasks")
public class TaskAction {
    
    private static final Long TEMPORARY_USER_ID = 1L;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<TaskResponse> getTasks() {
        return UniversalDao
                .findAllBySqlFile(Task.class, "FIND_BY_USER_ID", Map.of("userId", TEMPORARY_USER_ID))
                .stream()
                .map(TaskResponse::from)
                .toList();
    }
}
