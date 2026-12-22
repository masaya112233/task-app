package com.example.backend.auth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.web.csrf.CsrfToken;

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

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        // ① メールアドレスとパスワードを確かめる（間違っていれば例外 → 401）
        User user = authService.login(request);

        // ② JWT を入れた Cookie を作る
        ResponseCookie accessTokenCookie = authCookieService.createAccessTokenCookie(user);
        ResponseCookie refreshTokenCookie = authCookieService.createRefreshTokenCookie(user);

        // ③ Cookie をヘッダーに付けて、ユーザー情報を JSON で返す
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString(), refreshTokenCookie.toString())
                .body(LoginResponse.from(user));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshTokens(
            @CookieValue(name = AuthCookieService.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        // ① 送られてきたリフレッシュトークンを確かめて使い切る（だめなら例外 → 401）
        User user = refreshTokenService.verifyAndDeleteToken(refreshToken);

        // ② 新しいアクセストークンとリフレッシュトークンの Cookie を作る（ログインと同じ）
        ResponseCookie accessTokenCookie = authCookieService.createAccessTokenCookie(user);
        ResponseCookie refreshTokenCookie = authCookieService.createRefreshTokenCookie(user);

        // ③ Cookie を2つともヘッダーに付けて、ユーザー情報を JSON で返す
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString(), refreshTokenCookie.toString())
                .body(LoginResponse.from(user));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthCookieService.REFRESH_TOKEN_COOKIE, required = false) String refreshToken) {
        // ① この端末のリフレッシュトークンを DB から消す（なければ何もしない）
        refreshTokenService.deleteToken(refreshToken);

        // ② Cookie を2つとも消す指示を付けて、204 No Content（成功・返す中身なし）を返す
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE,
                        authCookieService.createExpiredAccessTokenCookie().toString(),
                        authCookieService.createExpiredRefreshTokenCookie().toString())
                .build();
    }

    @GetMapping("/me")
    public LoginResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        // 検証済みの JWT の sub（ユーザーの id）を取り出す
        Long userId = Long.valueOf(jwt.getSubject());

        // DB から最新のユーザー情報を取って返す
        User user = authService.getCurrentUser(userId);
        return LoginResponse.from(user);
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> issueCsrfToken(CsrfToken csrfToken) {
        // トークンの値を取り出すと、Spring Security が XSRF-TOKEN Cookie をレスポンスに付けてくれる
        // （フロントはこの Cookie を読んで、POST などのときにヘッダーに入れる）
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }
}
