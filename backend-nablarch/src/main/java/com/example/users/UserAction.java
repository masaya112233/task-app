package com.example.users;

import java.time.LocalDateTime;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.core.db.statement.exception.DuplicateStatementException;
import nablarch.fw.jaxrs.EntityResponse;
import nablarch.fw.web.HttpResponse;

import com.example.auth.CurrentUser;

@Path("/api/users")
public class UserAction {
    
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Valid
    public EntityResponse<UserResponse> createUser(CreateUserRequest request) {
        CurrentUser.requireAdmin();
        LocalDateTime now = LocalDateTime.now();

        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER.name());
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        try {
            UniversalDao.insert(user);
        } catch (DuplicateStatementException ex) {
            throw new EmailAlreadyExistsException();
        }

        EntityResponse<UserResponse> response = new EntityResponse<>();
        response.setStatusCode(HttpResponse.Status.CREATED.getStatusCode());
        response.setEntity(UserResponse.from(user));
        return response;
    }
}
