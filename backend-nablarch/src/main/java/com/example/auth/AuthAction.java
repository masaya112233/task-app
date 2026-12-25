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

/**
 * ログイン・ログアウトなど、認証の API。
 * トークンの保存は RefreshTokenService、Cookie の作成は AuthCookieService に任せ、ここでは処理の流れだけを書く。
 */
@Path("/api/auth")
public class AuthAction {
    
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * メールアドレスとパスワードを確かめ、トークンの Cookie を付けてログインした状態にする。
     * 画面でメールアドレスや権限を使えるように、ユーザーの情報も返す。
     */
    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Valid
    public UserResponse login(LoginRequest request, ExecutionContext context) {
        User user = findUserByCredentials(request);

        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        authCookieService.addLoginCookies(user, context);

        return UserResponse.from(user);
    }

    /**
     * リフレッシュトークンを確かめ、2つのトークンを新しいものに取り替える。
     * アクセストークンの期限は短いので、切れてもパスワードを入力し直さずに使い続けられるようにする。
     */
    @POST
    @Path("/refresh")
    @Produces(MediaType.APPLICATION_JSON)
    public UserResponse refreshTokens(HttpRequest request, ExecutionContext context) {
        String token = AuthCookieService.findCookieValue(request, AuthCookieService.REFRESH_TOKEN_COOKIE);
        RefreshTokenService refreshTokenService = SystemRepository.get("refreshTokenService");
        Long userId = refreshTokenService.consumeToken(token);

        // ユーザーを消すとトークンも消えるので、トークンがあればユーザーは必ずいる
        User user = UniversalDao.findById(User.class, userId);
        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        authCookieService.addLoginCookies(user, context);

        return UserResponse.from(user);
    }

    /**
     * この端末のリフレッシュトークンを DB から消し、ブラウザの Cookie も消す。
     * Cookie を消すだけだと、控えておいたトークンでログインを続けられてしまうため、DB からも消す。
     */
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

    /**
     * ログイン中のユーザーの情報を返す。
     * 画面の JavaScript からは HttpOnly の Cookie を読めないので、ログインしているかどうかをこの API で確かめる。
     */
    @GET
    @Path("/me")
    @Produces(MediaType.APPLICATION_JSON)
    public UserResponse getCurrentUser() {
        return UserResponse.from(CurrentUser.findUser());
    }

    /**
     * CSRF トークンを作り、Cookie で渡す。
     * ログインの API にもこのトークンが必要なので、ログインしていなくても呼べるようにしている。
     */
    @GET
    @Path("/csrf")
    public void issueCsrfToken(ExecutionContext context) {
        AuthCookieService authCookieService = SystemRepository.get("authCookieService");
        ((ServletExecutionContext) context).getServletResponse()
                .addCookie(authCookieService.createCsrfTokenCookie());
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
