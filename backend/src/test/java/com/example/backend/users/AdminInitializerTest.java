package com.example.backend.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class AdminInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminInitializer adminInitializer;

    @BeforeEach
    void 準備する() {
        // 文字列の引数は @InjectMocks では渡せないので、自分で new する
        adminInitializer = new AdminInitializer(
                userRepository, passwordEncoder, "admin@example.com", "adminpassword");
    }

    @Test
    void 管理者がいなければ作成する() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("adminpassword")).thenReturn("ハッシュ値");

        adminInitializer.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("ハッシュ値");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void 管理者がすでにいれば何もしない() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        adminInitializer.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any());
    }
}
