package vn.rikkeijb.renti.identity_service.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
public class AuthService {

    private final UserRepository users;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final Duration verificationTokenTtl;
    private final Duration resendCooldown;

    public AuthService(UserRepository users,
                       EmailVerificationTokenRepository verificationTokens,
                       PasswordEncoder passwordEncoder,
                       ApplicationEventPublisher events,
                       Clock clock,
                       @Value("${app.email-verification.token-ttl}") Duration verificationTokenTtl,
                       @Value("${app.email-verification.resend-cooldown}") Duration resendCooldown) {
        this.users = users;
        this.verificationTokens = verificationTokens;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.clock = clock;
        this.verificationTokenTtl = verificationTokenTtl;
        this.resendCooldown = resendCooldown;
    }

    /** FC-01: tạo tài khoản UNVERIFIED và gửi sự kiện để notification-service gửi email xác thực */
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_NOT_ALLOWED", "Không thể tự đăng ký tài khoản quản trị viên");
        }

        String email = UserRepository.normalize(request.email());
        if (users.existsByEmail(email)) {
            throw emailAlreadyExists();
        }

        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().trim(), request.role());
        user.setPhone(request.phone());
        try {
            user = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Hai request cùng email đến gần như đồng thời: ràng buộc UNIQUE trong database chặn request thứ hai
            throw emailAlreadyExists();
        }

        issueVerificationToken(user, EventRoutingKeys.USER_REGISTERED);
        return RegisterResponse.from(user);
    }

    /** Kích hoạt tài khoản bằng token trong email. Bấm lại đường dẫn sau khi đã kích hoạt vẫn coi là thành công. */
    @Transactional
    public void verifyEmail(String rawToken) {
        EmailVerificationToken token = verificationTokens.findByTokenHash(SecureTokens.sha256Hex(rawToken))
                .orElseThrow(AuthService::invalidVerificationToken);
        User user = token.getUser();
        Instant now = clock.instant();

        if (user.isLocked()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", "Tài khoản đã bị khóa");
        }
        if (user.getStatus() == UserStatus.ACTIVE) {
            return;
        }
        if (token.isUsed()) {
            throw invalidVerificationToken(); // Token cũ đã bị thay bằng token gửi lại sau đó
        }
        if (token.isExpired(now)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "VERIFICATION_TOKEN_EXPIRED",
                    "Đường dẫn xác thực đã hết hạn, vui lòng yêu cầu gửi lại email");
        }

        token.markUsed(now);
        user.setStatus(UserStatus.ACTIVE);
    }

    /**
     * Gửi lại email xác thực. Luôn im lặng khi email không tồn tại, đã kích hoạt hoặc vừa gửi xong,
     * để không ai dùng endpoint này dò xem email nào đã đăng ký.
     */
    @Transactional
    public void resendVerification(String email) {
        users.findByEmailNormalized(email)
                .filter(user -> user.getStatus() == UserStatus.UNVERIFIED)
                .ifPresent(user -> {
                    Instant now = clock.instant();
                    boolean sentRecently = verificationTokens.findFirstByUser_IdOrderByCreatedAtDesc(user.getId())
                            .map(last -> last.getCreatedAt().isAfter(now.minus(resendCooldown)))
                            .orElse(false);
                    if (sentRecently) {
                        return;
                    }
                    verificationTokens.invalidateAllUnused(user.getId(), now);
                    issueVerificationToken(user, EventRoutingKeys.USER_VERIFICATION_RESENT);
                });
    }

    private void issueVerificationToken(User user, String routingKey) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(verificationTokenTtl);
        String rawToken = SecureTokens.newToken();
        verificationTokens.save(new EmailVerificationToken(user, SecureTokens.sha256Hex(rawToken), expiresAt));

        events.publishEvent(new OutboundEvent(routingKey, new EmailVerificationRequestedEvent(
                String.valueOf(SnowflakeIdGenerator.nextId()),
                now,
                String.valueOf(user.getId()),
                user.getEmail(),
                user.getFullName(),
                user.getRole().name(),
                rawToken,
                expiresAt)));
    }

    private static BusinessException emailAlreadyExists() {
        return new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email đã được sử dụng");
    }

    private static BusinessException invalidVerificationToken() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_TOKEN", "Đường dẫn xác thực không hợp lệ");
    }
}