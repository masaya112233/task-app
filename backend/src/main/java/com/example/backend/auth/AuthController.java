package com.example.backend.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.users.User;
import com.example.backend.users.UserResponse;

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
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = authService.login(request);

        return ResponseEntity.ok()
                .headers(authCookieService.createLoginHeaders(user))
                .body(UserResponse.from(user));
    }

    /**
     * アクセストークンの期限が切れたときに、ログインし直さずにトークンを作り直す。
     * 送られてきたリフレッシュトークンは一度しか使えないので、2つとも新しくして返す。使えないトークンなら 401 になる。
     */
    @PostMapping("/refresh")
    public ResponseEntity<UserResponse> refreshTokens(
            @CookieValue(name = AuthCookieService.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        User user = refreshTokenService.verifyAndDeleteToken(refreshToken);

        return ResponseEntity.ok()
                .headers(authCookieService.createLoginHeaders(user))
                .body(UserResponse.from(user));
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
                .headers(authCookieService.createLogoutHeaders())
                .build();
    }

    /**
     * ログイン中のユーザーの情報を返す。
     * JWT に入っているユーザーの id を使って、DB から最新の情報を取り出す。
     */
    @GetMapping("/me")
    public UserResponse getCurrentUser(@CurrentUserId Long userId) {
        User user = authService.getCurrentUser(userId);
        return UserResponse.from(user);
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
