package vn.rikkeijb.renti.identity_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.rikkeijb.renti.identity_service.common.id.SnowflakeIdGenerator;
import vn.rikkeijb.renti.identity_service.common.security.SecureTokens;
import vn.rikkeijb.renti.identity_service.dto.auth.ForgotPasswordRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.ResetPasswordRequest;
import vn.rikkeijb.renti.identity_service.entity.PasswordResetToken;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.repository.PasswordResetTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.RefreshTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

class PasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T03:00:00Z");
    private static final String RAW_TOKEN = "raw-reset-token";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordResetTokenRepository tokenRepository = mock(PasswordResetTokenRepository.class);
    private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final User user = mock(User.class);

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        SnowflakeIdGenerator.init(1);
        service = new PasswordResetService(userRepository, tokenRepository, refreshTokenRepository, passwordEncoder,
                events, Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofMinutes(30), Duration.ofSeconds(60));
        when(user.getId()).thenReturn(42L);
        when(user.getEmail()).thenReturn("a@demo.vn");
        when(user.getFullName()).thenReturn("Nguyễn Văn A");
        when(user.getPasswordHash()).thenReturn("old-hash");
    }

    // ---- Quên mật khẩu ----

    @Test
    void unknownEmailDoesNothing() {
        when(userRepository.findByEmailNormalized("x@demo.vn")).thenReturn(Optional.empty());

        service.requestReset(new ForgotPasswordRequest("x@demo.vn"));

        verify(tokenRepository, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void lockedAccountDoesNothing() {
        when(user.isLocked()).thenReturn(true);
        when(userRepository.findByEmailNormalized("a@demo.vn")).thenReturn(Optional.of(user));

        service.requestReset(new ForgotPasswordRequest("a@demo.vn"));

        verify(tokenRepository, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void requestCreatesHashedTokenAndPublishesEvent() {
        when(userRepository.findByEmailNormalized("a@demo.vn")).thenReturn(Optional.of(user));
        when(tokenRepository.findFirstByUser_IdOrderByCreatedAtDesc(42L)).thenReturn(Optional.empty());

        service.requestReset(new ForgotPasswordRequest("a@demo.vn"));

        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).invalidateAllUnused(42L, NOW);
        verify(tokenRepository).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).hasSize(64);
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        verify(events).publishEvent(any(Object.class));
    }

    @Test
    void requestWithinCooldownDoesNothing() {
        when(userRepository.findByEmailNormalized("a@demo.vn")).thenReturn(Optional.of(user));
        when(tokenRepository.findFirstByUser_IdOrderByCreatedAtDesc(42L)).thenReturn(Optional.of(
                new PasswordResetToken(user, "h", NOW.plusSeconds(1800), NOW.minusSeconds(30))));

        service.requestReset(new ForgotPasswordRequest("a@demo.vn"));

        verify(tokenRepository, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    // ---- Đặt lại mật khẩu ----

    @Test
    void unknownTokenIsRejected() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(RAW_TOKEN, "newpass123")))
                .hasFieldOrPropertyWithValue("code", "INVALID_RESET_TOKEN");
    }

    @Test
    void usedTokenIsRejected() {
        PasswordResetToken token = tokenFor(NOW.plusSeconds(600));
        token.markUsed(NOW.minusSeconds(10));
        when(tokenRepository.findByTokenHash(SecureTokens.sha256Hex(RAW_TOKEN))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(RAW_TOKEN, "newpass123")))
                .hasFieldOrPropertyWithValue("code", "INVALID_RESET_TOKEN");
    }

    @Test
    void expiredTokenIsRejected() {
        when(tokenRepository.findByTokenHash(SecureTokens.sha256Hex(RAW_TOKEN)))
                .thenReturn(Optional.of(tokenFor(NOW.minusSeconds(1))));

        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(RAW_TOKEN, "newpass123")))
                .hasFieldOrPropertyWithValue("code", "RESET_TOKEN_EXPIRED");
    }

    @Test
    void sameAsOldPasswordIsRejected() {
        when(tokenRepository.findByTokenHash(SecureTokens.sha256Hex(RAW_TOKEN)))
                .thenReturn(Optional.of(tokenFor(NOW.plusSeconds(600))));
        when(passwordEncoder.matches("oldpass123", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> service.resetPassword(new ResetPasswordRequest(RAW_TOKEN, "oldpass123")))
                .hasFieldOrPropertyWithValue("code", "SAME_AS_OLD_PASSWORD");
    }

    @Test
    void validTokenChangesPasswordAndRevokesSessions() {
        PasswordResetToken token = tokenFor(NOW.plusSeconds(600));
        when(tokenRepository.findByTokenHash(SecureTokens.sha256Hex(RAW_TOKEN))).thenReturn(Optional.of(token));
        when(passwordEncoder.matches("newpass123", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("newpass123")).thenReturn("new-hash");

        service.resetPassword(new ResetPasswordRequest(RAW_TOKEN, "newpass123"));

        verify(user).changePassword("new-hash");
        verify(user).activateIfUnverified();
        assertThat(token.isUsed()).isTrue();
        verify(tokenRepository).invalidateAllUnused(42L, NOW);
        verify(refreshTokenRepository).revokeAllByUserId(42L);
    }

    private PasswordResetToken tokenFor(Instant expiresAt) {
        return new PasswordResetToken(user, SecureTokens.sha256Hex(RAW_TOKEN), expiresAt, NOW.minusSeconds(120));
    }
}