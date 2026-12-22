package com.example.backend.users;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException();
        }

        // パスワードはハッシュ化して保存する。権限は必ず USER にする
        User user = new User(request.email(), passwordEncoder.encode(request.password()), Role.USER);

        try {
            // すぐに INSERT して、重複のエラーをここで受け取れるようにする
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            // 上の確認の直後に、同じメールアドレスが別のリクエストで登録された場合（DB の UNIQUE 制約で止まる）
            throw new EmailAlreadyExistsException();
        }
    }
}
