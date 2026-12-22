package vn.rikkeijb.renti.identity_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.rikkeijb.renti.identity_service.common.event.OutboundEvent;
import vn.rikkeijb.renti.identity_service.common.exception.BusinessException;
import vn.rikkeijb.renti.identity_service.common.id.SnowflakeIdGenerator;
import vn.rikkeijb.renti.identity_service.common.security.SecureTokens;
import vn.rikkeijb.renti.identity_service.dto.auth.RegisterRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.RegisterResponse;
import vn.rikkeijb.renti.identity_service.entity.EmailVerificationToken;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import vn.rikkeijb.renti.identity_service.event.EmailVerificationRequestedEvent;
import vn.rikkeijb.renti.identity_service.event.EventRoutingKeys;
import vn.rikkeijb.renti.identity_service.repository.EmailVerificationTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-04T02:00:00Z");

    @Mock
    UserRepository users;

    @Mock
    EmailVerificationTokenRepository verificationTokens;

    @Mock
    ApplicationEventPublisher events;

    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // cost thấp cho test chạy nhanh
    AuthService authService;

    @BeforeAll
    static void initSnowflake() {
        SnowflakeIdGenerator.init(1);
    }

    @BeforeEach
    void setUp() {
        authService = new AuthService(users, verificationTokens, passwordEncoder, events,
                Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofHours(24), Duration.ofSeconds(60));
    }

    @Test
    void registerHashesPasswordStoresTokenHashAndPublishesEvent() {
        when(users.existsByEmail("an@demo.vn")).thenReturn(false);
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 123L);
            return user;
        });

        RegisterResponse response = authService.register(
                new RegisterRequest(" Nguyễn Văn An ", " An@Demo.VN ", "0912345678", "matkhau123", Role.TENANT));

        assertThat(response.id()).isEqualTo(123L);
        assertThat(response.email()).isEqualTo("an@demo.vn");
        assertThat(response.fullName()).isEqualTo("Nguyễn Văn An");
        assertThat(response.status()).isEqualTo(UserStatus.UNVERIFIED);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(savedUser.capture());
        assertThat(savedUser.getValue().getPasswordHash()).isNotEqualTo("matkhau123");
        assertThat(passwordEncoder.matches("matkhau123", savedUser.getValue().getPasswordHash())).isTrue();

        ArgumentCaptor<EmailVerificationToken> savedToken = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(verificationTokens).save(savedToken.capture());
        ArgumentCaptor<OutboundEvent> published = ArgumentCaptor.forClass(OutboundEvent.class);
        verify(events).publishEvent(published.capture());

        assertThat(published.getValue().routingKey()).isEqualTo(EventRoutingKeys.USER_REGISTERED);
        EmailVerificationRequestedEvent payload = (EmailVerificationRequestedEvent) published.getValue().payload();
        assertThat(payload.userId()).isEqualTo("123");
        // Database lưu mã băm của đúng token đã gửi đi, và token hết hạn sau 24 giờ
        assertThat(savedToken.getValue().getTokenHash()).isEqualTo(SecureTokens.sha256Hex(payload.verificationToken()));
        assertThat(savedToken.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmail("an@demo.vn")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("An", "an@demo.vn", "0912345678", "matkhau123", Role.TENANT)))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("EMAIL_ALREADY_EXISTS");
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void registerRejectsAdminRole() {
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("An", "an@demo.vn", "0912345678", "matkhau123", Role.ADMIN)))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("ROLE_NOT_ALLOWED");
    }

    @Test
    void verifyEmailActivatesUserAndMarksTokenUsed() {
        User user = new User("an@demo.vn", "hash", "An", Role.TENANT);
        EmailVerificationToken token = new EmailVerificationToken(user, SecureTokens.sha256Hex("raw"), NOW.plusSeconds(60));
        when(verificationTokens.findByTokenHash(SecureTokens.sha256Hex("raw"))).thenReturn(Optional.of(token));

        authService.verifyEmail("raw");

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(token.getUsedAt()).isEqualTo(NOW);
    }

    @Test
    void verifyEmailRejectsExpiredToken() {
        User user = new User("an@demo.vn", "hash", "An", Role.TENANT);
        EmailVerificationToken token = new EmailVerificationToken(user, SecureTokens.sha256Hex("raw"), NOW.minusSeconds(1));
        when(verificationTokens.findByTokenHash(SecureTokens.sha256Hex("raw"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.verifyEmail("raw"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("VERIFICATION_TOKEN_EXPIRED");
        assertThat(user.getStatus()).isEqualTo(UserStatus.UNVERIFIED);
    }

    @Test
    void verifyEmailRejectsUnknownToken() {
        when(verificationTokens.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyEmail("khong-ton-tai"))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo("INVALID_VERIFICATION_TOKEN");
    }
}