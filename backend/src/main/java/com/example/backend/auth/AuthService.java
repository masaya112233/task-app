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

    // メールアドレスとパスワードが正しければ User を返す。間違っていれば例外を投げる
    public User login(LoginRequest request) {
        // メールアドレスでユーザーを探す。いなければ失敗
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        // 入力されたパスワードと、DB のハッシュが合うか確かめる。合わなければ失敗
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return user;
    }

    // ログイン中のユーザーを id で取ってくる。いなければ例外（→ 401）
    public User getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);
    }
}
