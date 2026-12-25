package com.example.auth;

import com.example.token.JwtClaims;
import com.example.users.Role;
import com.example.users.User;

import nablarch.core.ThreadContext;
import nablarch.common.dao.NoDataException;
import nablarch.common.dao.UniversalDao;

/** ログイン中のユーザーの情報。1つのリクエストを処理する間だけ使える。 */
public final class CurrentUser {

    private static final String ROLE_KEY = "currentUserRole";

    private CurrentUser() {
    }

    static void set(JwtClaims claims) {
        ThreadContext.setUserId(String.valueOf(claims.userId()));
        ThreadContext.setObject(ROLE_KEY, claims.role());
    }

    public static Long getId() {
        return Long.valueOf(ThreadContext.getUserId());
    }

    /** DB からユーザーを探す。 */
    public static User findUser() {
        try {
            return UniversalDao.findById(User.class, getId());
        } catch (NoDataException ex) {
            // JWT は正しくても、ユーザーが削除されていることがある
            throw new UnauthenticatedException();
        }
    }

    /** 管理者でなければ 403 にする。 */
    public static void requireAdmin() {
        if (!Role.ADMIN.name().equals(ThreadContext.getObject(ROLE_KEY))) {
            throw new ForbiddenException();
        }
    }
}