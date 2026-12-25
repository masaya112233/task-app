package com.example.users;

import java.time.LocalDateTime;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import nablarch.common.dao.UniversalDao;
import nablarch.core.db.statement.exception.DuplicateStatementException;
import nablarch.fw.jaxrs.EntityResponse;
import nablarch.fw.web.HttpResponse;
import nablarch.core.repository.SystemRepository;
import nablarch.fw.ExecutionContext;

import com.example.auth.CurrentUser;
import com.example.auth.AuthCookieService;
import com.example.auth.RefreshTokenService;

/** ユーザーの登録と、パスワードの変更の API。 */
@Path("/api/users")
public class UserAction {
    
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /** 一般ユーザーを登録し、201 と登録したユーザーを返す。管理者だけが使える。 */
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
            // 先に探してから登録すると、同時に登録されたときに見逃すので、DB の重複エラーで判断する
            throw new EmailAlreadyExistsException();
        }

        EntityResponse<UserResponse> response = new EntityResponse<>();
        response.setStatusCode(HttpResponse.Status.CREATED.getStatusCode());
        response.setEntity(UserResponse.from(user));
        return response;
    }

    /**
     * 自分のパスワードを変更する。
     * パスワードを知られていたときのために、すべての端末のリフレッシュトークンを消し、今の端末にだけ新しいものを渡す。
     */
    @PUT
    @Path("/me/password")
    @Consumes(MediaType.APPLICATION_JSON)
    @Valid
    public void changePassword(ChangePasswordRequest request, ExecutionContext context) {
        User user = CurrentUser.findUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IncorrectPasswordException();
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        UniversalDao.update(user);

        // ほかの端末はログインし直しにし、今の端末だけはログインを続けられるようにする
        RefreshTokenService refreshTokenService = SystemRepository.get("refreshTokenService");
        refreshTokenService.deleteAllTokens(user.getId());
        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        authCookieService.addLoginCookies(user, context);
    }
}
