package com.example.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.backend.users.Role;
import com.example.backend.users.User;

@ExtendWith(MockitoExtension.class)
public class RefreshTokenServiceTest {

    // "abc" の SHA-256 のハッシュ値（広く知られている正解の値）
    private static final String TOKEN = "abc";
    private static final String TOKEN_HASH =
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    private final User user = new User("taro@example.com", "ハッシュ値", Role.USER);

    @BeforeEach
    void 準備する() {
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, Duration.ofDays(7));
    }

    // ---- 作成 ----

    @Test
    void 作成するとDBには元の値ではなくハッシュ値と7日後の期限が保存される() {
        String token = refreshTokenService.createToken(user);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        // 16進数の64文字で、元のトークンとは違う値
        assertThat(saved.getTokenHash()).matches("[0-9a-f]{64}").isNotEqualTo(token);
        // 実行にかかる時間の分だけずれるので、1分以内なら同じとみなす
        assertThat(saved.getExpiresAt())
                .isCloseTo(LocalDateTime.now().plusDays(7), within(1, ChronoUnit.MINUTES));
    }

    @Test
    void 作成したトークンはCookieに使える文字だけで毎回違う値になる() {
        String first = refreshTokenService.createToken(user);
        String second = refreshTokenService.createToken(user);

        // 32バイトを Base64（URL 用）にすると43文字になる
        assertThat(first).matches("[A-Za-z0-9_-]{43}");
        assertThat(second).isNotEqualTo(first);
    }

    // ---- 使い切り（更新） ----

    @Test
    void 有効なトークンなら持ち主を返しトークンを消す() {
        RefreshToken saved = new RefreshToken(user, TOKEN_HASH, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.of(saved));

        assertThat(refreshTokenService.verifyAndDeleteToken(TOKEN)).isSameAs(user);

        verify(refreshTokenRepository).delete(saved);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void トークンが送られてこなければ例外になる(String token) {
        assertThatThrownBy(() -> refreshTokenService.verifyAndDeleteToken(token))
                .isInstanceOf(UnauthenticatedException.class);

        // DB には一度も触らない
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void トークンがDBになければ例外になる() {
        when(refreshTokenRepository.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> refreshTokenService.verifyAndDeleteToken(TOKEN))
                .isInstanceOf(UnauthenticatedException.class);
    }

    @Test
    void トークンが期限切れなら例外になる() {
        RefreshToken expired = new RefreshToken(user, TOKEN_HASH, LocalDateTime.now().minusSeconds(1));
        when(refreshTokenRepository.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> refreshTokenService.verifyAndDeleteToken(TOKEN))
                .isInstanceOf(UnauthenticatedException.class);
    }

    // ---- 取り消し（ログアウト・パスワード変更） ----

    @Test
    void 取り消すとトークンを消す() {
        RefreshToken saved = new RefreshToken(user, TOKEN_HASH, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.of(saved));

        refreshTokenService.deleteToken(TOKEN);

        verify(refreshTokenRepository).delete(saved);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void トークンがなくても取り消しは例外にならない(String token) {
        refreshTokenService.deleteToken(token);

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void 取り消すトークンがDBになくても例外にならない() {
        when(refreshTokenRepository.findByTokenHash(TOKEN_HASH)).thenReturn(Optional.empty());

        refreshTokenService.deleteToken(TOKEN);

        verify(refreshTokenRepository, never()).delete(any());
    }

    @Test
    void ユーザーのトークンを全部取り消せる() {
        refreshTokenService.deleteAllTokens(user);

        verify(refreshTokenRepository).deleteByUser(user);
    }
}
