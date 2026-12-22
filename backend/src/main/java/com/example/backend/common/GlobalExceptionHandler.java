package com.example.backend.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.backend.auth.InvalidCredentialsException;
import com.example.backend.auth.UnauthenticatedException;
import com.example.backend.tasks.TaskNotFoundException;
import com.example.backend.users.EmailAlreadyExistsException;
import com.example.backend.users.IncorrectPasswordException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 入力チェックに引っかかったときに 400 を返す。メッセージは、最初に見つかった1つだけにする。 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidationError(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("入力内容が正しくありません");
        return new ErrorResponse(message);
    }

    /** リクエストの JSON を読み取れないときに 400 を返す。 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleInvalidJson(HttpMessageNotReadableException ex) {
        return new ErrorResponse("リクエストの形式が正しくありません");
    }

    /** ログインに失敗したときに 401 を返す。 */
    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleInvalidCredentials(InvalidCredentialsException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    /** ログインしていないときに 401 を返す。 */
    @ExceptionHandler(UnauthenticatedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleUnauthenticated(UnauthenticatedException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    /** タスクが見つからないときに 404 を返す。 */
    @ExceptionHandler(TaskNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleTaskNotFound(TaskNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    /** メールアドレスがすでに登録されているときに 409 を返す。 */
    @ExceptionHandler(EmailAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleEmailAlreadyExists(EmailAlreadyExistsException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    /**
     * パスワード変更で、現在のパスワードが違うときに 400 を返す。
     * 401 にすると、フロントがログイン切れと判断してしまうため、400 にする。
     */
    @ExceptionHandler(IncorrectPasswordException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleIncorrectPassword(IncorrectPasswordException ex) {
        return new ErrorResponse(ex.getMessage());
    }
}
