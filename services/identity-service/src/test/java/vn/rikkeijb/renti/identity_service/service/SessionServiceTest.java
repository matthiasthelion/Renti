package vn.rikkeijb.renti.identity_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.rikkeijb.renti.identity_service.common.exception.BusinessException;
import vn.rikkeijb.renti.identity_service.common.security.SecureTokens;
import vn.rikkeijb.renti.identity_service.dto.auth.LoginRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.LoginResponse;
import vn.rikkeijb.renti.identity_service.dto.auth.TokenResponse;
import vn.rikkeijb.renti.identity_service.entity.RefreshToken;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import vn.rikkeijb.renti.identity_service.repository.RefreshTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-04T02:00:00Z");
    private static final String PASSWORD = "matkhau123";

    @Mock
    UserRepository users;

    @Mock
    RefreshTokenRepository refreshTokens;

    @Mock
    JwtTokenService jwtTokenService;

    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    SessionService sessionService;

    @BeforeEach
    void setUp() {
        sessionService = new SessionService(users, refreshTokens, passwordEncoder, jwtTokenService,
                Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofDays(7));
    }

    @Test
    void unknownEmailAndWrongPasswordGiveDifferentCodesAndMessages() {
        when(users.findByEmailNormalized("khongco@demo.vn")).thenReturn(Optional.empty());
        when(users.findByEmailNormalized("an@demo.vn")).thenReturn(Optional.of(user(UserStatus.ACTIVE)));

        BusinessException notFound = catchThrowableOfType(BusinessException.class,
                () -> sessionService.login(new LoginRequest("khongco@demo.vn", PASSWORD)));
        BusinessException wrongPassword = catchThrowableOfType(BusinessException.class,
                () -> sessionService.login(new LoginRequest("an@demo.vn", "sai-mat-khau")));

        assertThat(notFound.getCode()).isEqualTo("ACCOUNT_NOT_FOUND");
        assertThat(wrongPassword.getCode()).isEqualTo("WRONG_PASSWORD");
        assertThat(notFound.getMessage()).isNotEqualTo(wrongPassword.getMessage());
        verifyNoInteractions(jwtTokenService);
    }

    @Test
    void unverifiedAccountCannotLogIn() {
        when(users.findByEmailNormalized("an@demo.vn")).thenReturn(Optional.of(user(UserStatus.UNVERIFIED)));

        BusinessException ex = catchThrowableOfType(BusinessException.class,
                () -> sessionService.login(new LoginRequest("an@demo.vn", PASSWORD)));

        assertThat(ex.getCode()).isEqualTo("EMAIL_NOT_VERIFIED");
    }

    @Test
    void lockedAccountCannotLogIn() {
        when(users.findByEmailNormalized("an@demo.vn")).thenReturn(Optional.of(user(UserStatus.LOCKED)));

        BusinessException ex = catchThrowableOfType(BusinessException.class,
                () -> sessionService.login(new LoginRequest("an@demo.vn", PASSWORD)));

        assertThat(ex.getCode()).isEqualTo("ACCOUNT_LOCKED");
    }

    @Test
    void loginIssuesTokensAndStoresOnlyRefreshTokenHash() {
        User user = user(UserStatus.ACTIVE);
        when(users.findByEmailNormalized("an@demo.vn")).thenReturn(Optional.of(user));
        when(jwtTokenService.issueAccessToken(user)).thenReturn(new AccessToken("jwt-value", 900));

        LoginResponse response = sessionService.login(new LoginRequest("an@demo.vn", PASSWORD));

        assertThat(response.accessToken()).isEqualTo("jwt-value");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(900);
        assertThat(response.refreshToken()).hasSize(43);
        assertThat(response.user().id()).isEqualTo(123L);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokens).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).isEqualTo(SecureTokens.sha256Hex(response.refreshToken()));
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
    }

    @Test
    void refreshIssuesNewAccessTokenAndKeepsRefreshToken() {
        User user = user(UserStatus.ACTIVE);
        RefreshToken token = new RefreshToken(user, SecureTokens.sha256Hex("raw"), NOW.plus(Duration.ofDays(1)));
        when(refreshTokens.findByTokenHash(SecureTokens.sha256Hex("raw"))).thenReturn(Optional.of(token));
        when(jwtTokenService.issueAccessToken(user)).thenReturn(new AccessToken("new-jwt", 900));

        TokenResponse response = sessionService.refresh("raw");

        assertThat(response.accessToken()).isEqualTo("new-jwt");
        assertThat(response.refreshToken()).isEqualTo("raw");
    }

    @Test
    void refreshRejectsRevokedAndExpiredTokens() {
        User user = user(UserStatus.ACTIVE);
        RefreshToken revoked = new RefreshToken(user, SecureTokens.sha256Hex("revoked"), NOW.plus(Duration.ofDays(1)));
        revoked.revoke();
        RefreshToken expired = new RefreshToken(user, SecureTokens.sha256Hex("expired"), NOW.minusSeconds(1));
        when(refreshTokens.findByTokenHash(SecureTokens.sha256Hex("revoked"))).thenReturn(Optional.of(revoked));
        when(refreshTokens.findByTokenHash(SecureTokens.sha256Hex("expired"))).thenReturn(Optional.of(expired));

        assertThat(catchThrowableOfType(BusinessException.class, () -> sessionService.refresh("revoked")).getCode())
                .isEqualTo("INVALID_REFRESH_TOKEN");
        assertThat(catchThrowableOfType(BusinessException.class, () -> sessionService.refresh("expired")).getCode())
                .isEqualTo("INVALID_REFRESH_TOKEN");
    }

    @Test
    void logoutRevokesToken() {
        RefreshToken token = new RefreshToken(user(UserStatus.ACTIVE), SecureTokens.sha256Hex("raw"), NOW.plus(Duration.ofDays(1)));
        when(refreshTokens.findByTokenHash(SecureTokens.sha256Hex("raw"))).thenReturn(Optional.of(token));

        sessionService.logout("raw");

        assertThat(token.isRevoked()).isTrue();
    }

    private User user(UserStatus status) {
        User user = new User("an@demo.vn", passwordEncoder.encode(PASSWORD), "Nguyễn Văn An", Role.TENANT);
        user.setStatus(status);
        ReflectionTestUtils.setField(user, "id", 123L);
        return user;
    }
}