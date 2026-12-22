package com.example.backend.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * メールアドレスとパスワードを確かめ、正しければユーザーを返す。
     * 登録されているかどうかを知られないように、どちらが間違っていても同じ例外を投げる。
     */
    public User login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return user;
    }

    /** ログイン中のユーザーを id で探して返す。見つからなければ例外を投げる（401 になる）。 */
    public User getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);
    }
}
