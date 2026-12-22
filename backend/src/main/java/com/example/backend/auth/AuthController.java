package com.example.backend.auth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.users.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService authCookieService;
    private final RefreshTokenService refreshTokenService;

    public AuthController(
            AuthService authService,
            AuthCookieService authCookieService,
            RefreshTokenService refreshTokenService) {
        this.authService = authService;
        this.authCookieService = authCookieService;
        this.refreshTokenService = refreshTokenService;
    }

    /**
     * ログインする。
     * メールアドレスとパスワードが正しければ、2つのトークンを Cookie に入れ、ユーザー情報を返す。間違っていれば 401 になる。
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = authService.login(request);

        ResponseCookie accessTokenCookie = authCookieService.createAccessTokenCookie(user);
        ResponseCookie refreshTokenCookie = authCookieService.createRefreshTokenCookie(user);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString(), refreshTokenCookie.toString())
                .body(LoginResponse.from(user));
    }

    /**
     * アクセストークンの期限が切れたときに、ログインし直さずにトークンを作り直す。
     * 送られてきたリフレッシュトークンは一度しか使えないので、2つとも新しくして返す。使えないトークンなら 401 になる。
     */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshTokens(
            @CookieValue(name = AuthCookieService.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        User user = refreshTokenService.verifyAndDeleteToken(refreshToken);

        ResponseCookie accessTokenCookie = authCookieService.createAccessTokenCookie(user);
        ResponseCookie refreshTokenCookie = authCookieService.createRefreshTokenCookie(user);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString(), refreshTokenCookie.toString())
                .body(LoginResponse.from(user));
    }

    /**
     * ログアウトする。
     * この端末のリフレッシュトークンを DB から消し、ブラウザの Cookie も2つとも消す。ログインしていなくても成功（204）にする。
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthCookieService.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        refreshTokenService.deleteToken(refreshToken);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE,
                        authCookieService.createExpiredAccessTokenCookie().toString(),
                        authCookieService.createExpiredRefreshTokenCookie().toString())
                .build();
    }

    /**
     * ログイン中のユーザーの情報を返す。
     * JWT に入っているユーザーの id を使って、DB から最新の情報を取り出す。
     */
    @GetMapping("/me")
    public LoginResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());

        User user = authService.getCurrentUser(userId);
        return LoginResponse.from(user);
    }

    /**
     * CSRF トークンを発行する。
     * トークンの値を取り出すと、Spring Security が XSRF-TOKEN という Cookie をレスポンスに付ける。
     * フロントはこの値を読み、POST などのときにヘッダーに入れて送る。
     */
    @GetMapping("/csrf")
    public ResponseEntity<Void> issueCsrfToken(CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }
}
