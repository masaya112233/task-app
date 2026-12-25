package com.example.users;

/**
 * ユーザーの情報として返す JSON。
 * パスワードのハッシュ値を誤って返さないように、User をそのまま返さず、必要な項目だけを入れる。
 */
public record UserResponse(Long id, String email, String role) {
    
    /** User から、返してよい項目だけを取り出す。 */
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
