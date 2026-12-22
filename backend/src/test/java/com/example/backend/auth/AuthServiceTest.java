package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.backend.users.Role;
import com.example.backend.users.User;
import com.example.backend.users.UserRepository;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private final User user = new User("taro@example.com", "ハッシュ値", Role.USER);
    private final LoginRequest request = new LoginRequest("taro@example.com", "password123");

    @Test
    void メールアドレスとパスワードが正しければユーザーを返す() {
        when(userRepository.findByEmail("taro@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "ハッシュ値")).thenReturn(true);

        assertThat(authService.login(request)).isSameAs(user);
    }

    // 登録の有無を知られないように、次の2つは同じ例外（同じメッセージ）にする
    @Test
    void メールアドレスが登録されていなければログインできない() {
        when(userRepository.findByEmail("taro@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("メールアドレスまたはパスワードが正しくありません");
    }

    @Test
    void パスワードが違えばログインできない() {
        when(userRepository.findByEmail("taro@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "ハッシュ値")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("メールアドレスまたはパスワードが正しくありません");
    }

    @Test
    void ログイン中のユーザーをidで取得できる() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThat(authService.getCurrentUser(1L)).isSameAs(user);
    }

    @Test
    void ログイン中のユーザーが見つからなければ例外になる() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getCurrentUser(1L))
                .isInstanceOf(UnauthenticatedException.class);
    }
}
