package com.example.backend.users;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.auth.RefreshTokenService;
import com.example.backend.auth.UnauthenticatedException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {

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

    // 自分のパスワードを変更する。Cookie を作り直せるように、変更したユーザーを返す
    @Transactional
    public User changePassword(Long userId, ChangePasswordRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);

        // 現在のパスワードが合っているか確かめる（席を離れたすきに、他の人に変えられるのを防ぐ）
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IncorrectPasswordException();
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));

        // リフレッシュトークンを全部消して、他の端末がログインを続けられないようにする
        refreshTokenService.deleteAllTokens(user);

        return user;
    }
}
