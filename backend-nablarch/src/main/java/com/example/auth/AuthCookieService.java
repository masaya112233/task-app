package com.example.auth;

import com.example.token.JwtClaims;
import com.example.token.JwtService;
import com.example.users.User;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import nablarch.fw.web.HttpCookie;
import nablarch.fw.web.HttpRequest;
import nablarch.fw.ExecutionContext;
import nablarch.fw.web.servlet.ServletExecutionContext;

import com.example.token.RandomTokenGenerator;

/**
 * 認証に使う Cookie を作る。
 * 名前・path・期限などの設定がずれると、Cookie を消せなくなったり安全でなくなったりするので、1か所にまとめる。
 */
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
    private RefreshTokenService refreshTokenService;
    private int accessTokenTtlSeconds;
    private boolean secure;

    /** ログインした状態にするため、アクセストークンとリフレッシュトークンの Cookie をレスポンスに付ける。 */
    public void addLoginCookies(User user, ExecutionContext context) {
        String refreshToken = refreshTokenService.createToken(user.getId());

        // RESTful 用の Nablarch は HttpResponse の Cookie を書き出さないので、サーブレットのレスポンスに直接付ける
        HttpServletResponse response = ((ServletExecutionContext) context).getServletResponse();
        response.addCookie(createAccessTokenCookie(user));
        response.addCookie(createRefreshTokenCookie(refreshToken));
    }

    /**
     * アクセストークン（JWT）を作り、それを入れた Cookie を返す。
     * 使えなくなった JWT が送られ続けないように、Cookie も JWT と同じ期限で消えるようにする。
     */
    public Cookie createAccessTokenCookie(User user) {
        String token = jwtService.create(new JwtClaims(user.getId(), user.getRole()));

        return createCookie(ACCESS_TOKEN_COOKIE, token, ACCESS_TOKEN_PATH, accessTokenTtlSeconds);
    }

    /** リフレッシュトークンを入れた Cookie を返す。 */
    public Cookie createRefreshTokenCookie(String token) {
        return createCookie(REFRESH_TOKEN_COOKIE, token, REFRESH_TOKEN_PATH, refreshTokenTtlSeconds);
    }

    /**
     * ブラウザに残っているアクセストークンを消すための Cookie を返す。
     * サーバーからは直接消せないので、名前と path が同じで期限が 0 秒の Cookie を送り、ブラウザに消してもらう。
     */
    public Cookie createExpiredAccessTokenCookie() {
        return createCookie(ACCESS_TOKEN_COOKIE, "", ACCESS_TOKEN_PATH, 0);
    }

    /** ブラウザに残っているリフレッシュトークンを消すための Cookie を返す。仕組みはアクセストークンと同じ。 */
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

    /**
     * 共通の設定をした Cookie を作る。
     *
     * <ul>
     * <li>HttpOnly：悪意のある JavaScript に読まれないようにする
     * <li>Secure：暗号化された通信（HTTPS）でだけ送る。開発中は HTTP なので、設定で切り替える
     * <li>SameSite=Lax：別のサイトからの POST などでは送られないようにする
     * </ul>
     */
    private Cookie createCookie(String name, String value, String path, int maxAge) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setAttribute("SameSite", "Lax");
        cookie.setPath(path);
        cookie.setMaxAge(maxAge);
        return cookie;
    }

    // 以下の setter は、Nablarch が XML に書かれた値を渡すために使う
    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public void setRefreshTokenService(RefreshTokenService refreshTokenService) {
        this.refreshTokenService = refreshTokenService;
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
