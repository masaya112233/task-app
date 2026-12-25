package com.example.auth;

import java.util.Map;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.users.User;
import com.example.users.UserResponse;

import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.servlet.http.HttpServletResponse;

import nablarch.common.dao.NoDataException;
import nablarch.common.dao.UniversalDao;
import nablarch.core.repository.SystemRepository;
import nablarch.fw.ExecutionContext;
import nablarch.fw.web.servlet.ServletExecutionContext;
import nablarch.fw.web.HttpRequest;

@Path("/api/auth")
public class AuthAction {
    
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Valid
    public UserResponse login(LoginRequest request, ExecutionContext context) {
        User user = findUserByCredentials(request);

        addLoginCookies(user, context);

        return UserResponse.from(user);
    }

    @POST
    @Path("/refresh")
    @Produces(MediaType.APPLICATION_JSON)
    public UserResponse refreshTokens(HttpRequest request, ExecutionContext context) {
        String token = AuthCookieService.findCookieValue(request, AuthCookieService.REFRESH_TOKEN_COOKIE);
        RefreshTokenService refreshTokenService = SystemRepository.get("refreshTokenService");
        Long userId = refreshTokenService.consumeToken(token);

        // ユーザーを消すとトークンも消えるので、トークンがあればユーザーは必ずいる
        User user = UniversalDao.findById(User.class, userId);
        addLoginCookies(user, context);

        return UserResponse.from(user);
    }

    @POST
    @Path("/logout")
    public void logout(HttpRequest request, ExecutionContext context) {
        String token = AuthCookieService.findCookieValue(request, AuthCookieService.REFRESH_TOKEN_COOKIE);
        RefreshTokenService refreshTokenService = SystemRepository.get("refreshTokenService");
        refreshTokenService.deleteToken(token);

        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        HttpServletResponse response = ((ServletExecutionContext) context).getServletResponse();
        response.addCookie(authCookieService.createExpiredAccessTokenCookie());
        response.addCookie(authCookieService.createExpiredRefreshTokenCookie());
    }

    @GET
    @Path("/me")
    @Produces(MediaType.APPLICATION_JSON)
    public UserResponse getCurrentUser() {
        try {
            return UserResponse.from(UniversalDao.findById(User.class, CurrentUser.getId()));
        } catch (NoDataException ex) {
            // JWT は正しくても、ユーザーが削除されていることがある
            throw new UnauthenticatedException();
        }
    }

    @GET
    @Path("/csrf")
    public void issueCsrfToken(ExecutionContext context) {
        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        ((ServletExecutionContext) context).getServletResponse()
                .addCookie(authCookieService.createCsrfTokenCookie());
    }

    /** ログインした状態にするため、アクセストークンとリフレッシュトークンの Cookie を付ける。 */
    private void addLoginCookies(User user, ExecutionContext context) {
        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        RefreshTokenService refreshTokenService = SystemRepository.get("refreshTokenService");
        String refreshToken = refreshTokenService.createToken(user.getId());

        // RESTful 用の Nablarch は HttpResponse の Cookie を書き出さないので、サーブレットのレスポンスに直接付ける
        HttpServletResponse response = ((ServletExecutionContext) context).getServletResponse();
        response.addCookie(authCookieService.createAccessTokenCookie(user));
        response.addCookie(authCookieService.createRefreshTokenCookie(refreshToken));
    }

    /**
     * メールアドレスとパスワードが正しいユーザーを返す。
     * 登録されているかどうかを知られないように、どちらが間違っていても同じ例外を投げる。
     */
    private User findUserByCredentials(LoginRequest request) {
        User user;
        try {
            user = UniversalDao.findBySqlFile(
                    User.class,
                    "FIND_BY_EMAIL",
                    Map.of("email", request.email()));
        } catch (NoDataException ex) {
            throw new InvalidCredentialsException();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return user;
    }
}
