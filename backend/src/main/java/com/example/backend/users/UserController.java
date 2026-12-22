package com.example.backend.users;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.auth.AuthCookieService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthCookieService authCookieService;

    public UserController(UserService userService, AuthCookieService authCookieService) {
        this.userService = userService;
        this.authCookieService = authCookieService;
    }

    /**
     * ユーザーを登録し、201 と登録したユーザーを返す。
     * 管理者だけが呼べる（制限は SecurityConfig で設定している）。
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    /**
     * ログイン中のユーザーのパスワードを変更し、204（返す中身なし）を返す。
     * 変更するとリフレッシュトークンが全部消えるので、操作した端末には新しい Cookie を渡してログインを続けられるようにする。
     */
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = userService.changePassword(userId, request);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE,
                        authCookieService.createAccessTokenCookie(user).toString(),
                        authCookieService.createRefreshTokenCookie(user).toString())
                .build();
    }
}
