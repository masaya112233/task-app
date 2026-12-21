package com.example.backend.auth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.backend.users.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    private final AuthService authService;
    private final AuthCookieService authCookieService;

    public AuthController(AuthService authService, AuthCookieService authCookieService) {
        this.authService = authService;
        this.authCookieService = authCookieService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        // ① メールアドレスとパスワードを確かめる（間違っていれば例外 → 401）
        User user = authService.login(request);

        // ② JWT を入れた Cookie を作る
        ResponseCookie cookie = authCookieService.createAccessTokenCookie(user);
        ResponseCookie refreshCookie = authCookieService.createRefreshTokenCookie(user);

        // ③ Cookie をヘッダーに付けて、ユーザー情報を JSON で返す
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString(), refreshCookie.toString())
                .body(LoginResponse.from(user));
    }

    @GetMapping("/me")
    public LoginResponse me(@AuthenticationPrincipal Jwt jwt) {
        // 検証済みの JWT の sub（ユーザーの id）を取り出す
        Long userId = Long.valueOf(jwt.getSubject());

        // DB から最新のユーザー情報を取って返す
        User user = authService.getCurrentUser(userId);
        return LoginResponse.from(user);
    }
}
