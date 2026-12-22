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

    /**
     * ユーザーを登録する。パスワードはハッシュ化して保存し、権限は必ず USER にする。
     * メールアドレスがすでに使われていれば例外を投げる。
     * 確認した直後に同じメールアドレスが別のリクエストで登録されることもあるので、すぐに DB へ保存し、DB の重複エラーも同じ例外に変える。
     */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException();
        }

        User user = new User(request.email(), passwordEncoder.encode(request.password()), Role.USER);

        try {
            return UserResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException();
        }
    }

    /**
     * 自分のパスワードを変更し、変更したユーザーを返す。
     * 席を離れたすきに他の人に変えられないように、現在のパスワードが合っているか確かめる。違えば例外を投げる。
     * 変更したら、ほかの端末でログインを続けられないように、リフレッシュトークンを全部消す。
     */
    @Transactional
    public User changePassword(Long userId, ChangePasswordRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(UnauthenticatedException::new);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IncorrectPasswordException();
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));

        refreshTokenService.deleteAllTokens(user);

        return user;
    }
}
