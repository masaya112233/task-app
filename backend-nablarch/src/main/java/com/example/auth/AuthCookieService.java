package com.example.auth;

import com.example.token.JwtClaims;
import com.example.token.JwtService;
import com.example.users.User;

import jakarta.servlet.http.Cookie;

import nablarch.fw.web.HttpCookie;
import nablarch.fw.web.HttpRequest;

import com.example.token.RandomTokenGenerator;

public class AuthCookieService {

    public static final String REFRESH_TOKEN_COOKIE = "refresh_token";
    // 長く使えるトークンなので、必要な API にだけ送られるようにする
    private static final String REFRESH_TOKEN_PATH = "/api/auth";
    private int refreshTokenTtlSeconds;
    
    public static final String ACCESS_TOKEN_COOKIE = "access_token";
    private static final String ACCESS_TOKEN_PATH = "/api";

    // フロントが読む名前なので、変えるときはフロントの csrf.ts も合わせる
    public static final String CSRF_TOKEN_COOKIE = "XSRF-TOKEN";
    // Cookie は、path の下にある画面の JavaScript からしか読めないので、すべての画面を対象にする
    private static final String CSRF_TOKEN_PATH = "/";
    // 期限を決めず、ブラウザを閉じたら消えるようにする
    private static final int UNTIL_BROWSER_CLOSES = -1;

    private final RandomTokenGenerator randomTokenGenerator = new RandomTokenGenerator();

    private JwtService jwtService;
    private int accessTokenTtlSeconds;
    private boolean secure;

    /** アクセストークン（JWT）を作り、それを入れた Cookie を返す。Cookie は JWT と同じ期限で消える。 */
    public Cookie createAccessTokenCookie(User user) {
        String token = jwtService.create(new JwtClaims(user.getId(), user.getRole()));

        return createCookie(ACCESS_TOKEN_COOKIE, token, ACCESS_TOKEN_PATH, accessTokenTtlSeconds);
    }

    /** リフレッシュトークンを入れた Cookie を返す。 */
    public Cookie createRefreshTokenCookie(String token) {
        return createCookie(REFRESH_TOKEN_COOKIE, token, REFRESH_TOKEN_PATH, refreshTokenTtlSeconds);
    }

    /** ブラウザに残っているアクセストークンを消すための Cookie を返す。 */
    public Cookie createExpiredAccessTokenCookie() {
        return createCookie(ACCESS_TOKEN_COOKIE, "", ACCESS_TOKEN_PATH, 0);
    }

    /** ブラウザに残っているリフレッシュトークンを消すための Cookie を返す。 */
    public Cookie createExpiredRefreshTokenCookie() {
        return createCookie(REFRESH_TOKEN_COOKIE, "", REFRESH_TOKEN_PATH, 0);
    }

    /** CSRF トークンを作り、それを入れた Cookie を返す。 */
    public Cookie createCsrfTokenCookie() {
        Cookie cookie = createCookie(
                CSRF_TOKEN_COOKIE, randomTokenGenerator.generate(), CSRF_TOKEN_PATH, UNTIL_BROWSER_CLOSES);
        // フロントの JavaScript が値を読み、ヘッダーに入れて送り返すため
        cookie.setHttpOnly(false);
        return cookie;
    }

    /** リクエストの Cookie の値を返す。なければ null を返す。 */
    public static String findCookieValue(HttpRequest request, String name) {
        HttpCookie cookies = request.getCookie();
        return cookies == null ? null : cookies.get(name);
    }

    private Cookie createCookie(String name, String value, String path, int maxAge) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setAttribute("SameSite", "Lax");
        cookie.setPath(path);
        cookie.setMaxAge(maxAge);
        return cookie;
    }

    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public void setAccessTokenTtlSeconds(int accessTokenTtlSeconds) {
        this.accessTokenTtlSeconds = accessTokenTtlSeconds;
    }

    public void setRefreshTokenTtlSeconds(int refreshTokenTtlSeconds) {
        this.refreshTokenTtlSeconds = refreshTokenTtlSeconds;
    }

    public void setSecure(boolean secure) {
        this.secure = secure;
    }
}
