package com.example.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.ws.rs.core.MediaType;

import nablarch.core.message.ApplicationException;
import nablarch.fw.ExecutionContext;
import nablarch.fw.jaxrs.ErrorResponseBuilder;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.web.HttpResponse;

import com.example.tasks.TaskNotFoundException;
import com.example.users.EmailAlreadyExistsException;
import com.example.users.IncorrectPasswordException;
import com.example.auth.InvalidCredentialsException;
import com.example.auth.UnauthenticatedException;
import com.example.auth.InvalidCsrfTokenException;
import com.example.auth.ForbiddenException;
import com.example.users.IncorrectPasswordException;

public class JsonErrorResponseBuilder extends ErrorResponseBuilder{
    
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public HttpResponse build(HttpRequest request, ExecutionContext context, Throwable throwable) {
        if (throwable instanceof ApplicationException ex) {
            String message = ex.getMessages().get(0).formatMessage();
            return createResponse(HttpResponse.Status.BAD_REQUEST, message);
        }
        if (throwable instanceof TaskNotFoundException ex) {
            return createResponse(HttpResponse.Status.NOT_FOUND, ex.getMessage());
        }
        if (throwable instanceof EmailAlreadyExistsException ex) {
            return createResponse(HttpResponse.Status.CONFLICT, ex.getMessage());
        }
        if (throwable instanceof InvalidCredentialsException ex) {
            return createResponse(HttpResponse.Status.UNAUTHORIZED, ex.getMessage());
        }
        if (throwable instanceof UnauthenticatedException ex) {
            return createResponse(HttpResponse.Status.UNAUTHORIZED, ex.getMessage());
        }
        if (throwable instanceof InvalidCsrfTokenException ex) {
            return createResponse(HttpResponse.Status.FORBIDDEN, ex.getMessage());
        }
        if (throwable instanceof ForbiddenException ex) {
            return createResponse(HttpResponse.Status.FORBIDDEN, ex.getMessage());
        }
        if (throwable instanceof IncorrectPasswordException ex) {
            return createResponse(HttpResponse.Status.BAD_REQUEST, ex.getMessage());
        }
        return super.build(request, context, throwable);
    }

    private HttpResponse createResponse(HttpResponse.Status status, String message) {
        HttpResponse response = new HttpResponse(status.getStatusCode());
        response.setContentType(MediaType.APPLICATION_JSON + ";charset=UTF-8");
        try {
            response.write(objectMapper.writeValueAsString(new ErrorResponse(message)));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("エラーの JSON を作れませんでした", ex);
        }
        return response;
    }
}
