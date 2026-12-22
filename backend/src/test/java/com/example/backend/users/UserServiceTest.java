package com.example.backend.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.backend.auth.RefreshTokenService;
import com.example.backend.auth.UnauthenticatedException;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UserService userService;

    private final CreateUserRequest createRequest =
            new CreateUserRequest("taro@example.com", "password123");

    private final ChangePasswordRequest changeRequest =
            new ChangePasswordRequest("oldpassword", "newpassword");

    // ---- ユーザー登録 ----

    @Test
    void 登録するとパスワードはハッシュ化され権限はUSERになる() {
        when(userRepository.existsByEmail("taro@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("ハッシュ値");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.createUser(createRequest);

        // ArgumentCaptor：偽物に渡された値をつかまえて、中身を調べる道具
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("taro@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("ハッシュ値");
        assertThat(saved.getRole()).isEqualTo(Role.USER);

        assertThat(response.email()).isEqualTo("taro@example.com");
        assertThat(response.role()).isEqualTo(Role.USER);
    }

    @Test
    void メールアドレスが登録済みなら登録できない() {
        when(userRepository.existsByEmail("taro@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(createRequest))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void 確認の直後に同じメールアドレスが登録されたときも重複の例外になる() {
        // 確認では見つからなかったのに、保存で DB の UNIQUE 制約に引っかかった状況
        when(userRepository.existsByEmail("taro@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("UNIQUE 制約違反"));

        assertThatThrownBy(() -> userService.createUser(createRequest))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    // ---- パスワード変更 ----

    @Test
    void 現在のパスワードが合っていれば変更し他の端末のトークンを消す() {
        User user = new User("taro@example.com", "古いハッシュ値", Role.USER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldpassword", "古いハッシュ値")).thenReturn(true);
        when(passwordEncoder.encode("newpassword")).thenReturn("新しいハッシュ値");

        User result = userService.changePassword(1L, changeRequest);

        assertThat(result).isSameAs(user);
        assertThat(user.getPasswordHash()).isEqualTo("新しいハッシュ値");
        verify(refreshTokenService).deleteAllTokens(user);
    }

    @Test
    void 現在のパスワードが違えば変更せずトークンも消さない() {
        User user = new User("taro@example.com", "古いハッシュ値", Role.USER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldpassword", "古いハッシュ値")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, changeRequest))
                .isInstanceOf(IncorrectPasswordException.class);

        assertThat(user.getPasswordHash()).isEqualTo("古いハッシュ値");
        verify(refreshTokenService, never()).deleteAllTokens(any());
    }

    @Test
    void ユーザーが見つからなければパスワードを変更できない() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.changePassword(1L, changeRequest))
                .isInstanceOf(UnauthenticatedException.class);

        verify(refreshTokenService, never()).deleteAllTokens(any());
    }
}
