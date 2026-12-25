package com.example.auth;

import com.example.token.JwtClaims;
import com.example.users.Role;
import com.example.users.User;

import nablarch.common.dao.NoDataException;
import nablarch.common.dao.UniversalDao;
import nablarch.core.ThreadContext;

/**
 * ログイン中のユーザーの情報。1つのリクエストを処理する間だけ使える。
 * どの API からも引数で渡さずに使えるように、JwtAuthenticationHandler が最初に入れておく。
 */
public final class CurrentUser {

    private static final String ROLE_KEY = "currentUserRole";

    private CurrentUser() {
    }

    /** JWT から取り出した情報を入れる。ほかの処理から書き換えられないように、同じパッケージからだけ呼べるようにする。 */
    static void set(JwtClaims claims) {
        ThreadContext.setUserId(String.valueOf(claims.userId()));
        ThreadContext.setObject(ROLE_KEY, claims.role());
    }

    /** ログイン中のユーザーの ID を返す。 */
    public static Long getId() {
        return Long.valueOf(ThreadContext.getUserId());
    }

    /** ログイン中のユーザーを DB から探す。ID だけで足りるときは、DB を使わない getId を使う。 */
    public static User findUser() {
        try {
            return UniversalDao.findById(User.class, getId());
        } catch (NoDataException ex) {
            // JWT は正しくても、ユーザーが削除されていることがある
            throw new UnauthenticatedException();
        }
    }

    /**
     * 管理者でなければ 403 にする。
     * ハンドラで URL ごとに確かめると、書き忘れた API を誰でも使えてしまうので、API の処理の最初に呼ぶ。
     */
    public static void requireAdmin() {
        if (!Role.ADMIN.name().equals(ThreadContext.getObject(ROLE_KEY))) {
            throw new ForbiddenException();
        }
    }
}