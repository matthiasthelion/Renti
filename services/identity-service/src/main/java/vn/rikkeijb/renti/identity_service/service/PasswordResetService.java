package vn.rikkeijb.renti.identity_service.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.identity_service.common.event.OutboundEvent;
import vn.rikkeijb.renti.identity_service.common.exception.BusinessException;
import vn.rikkeijb.renti.identity_service.common.id.SnowflakeIdGenerator;
import vn.rikkeijb.renti.identity_service.common.security.SecureTokens;
import vn.rikkeijb.renti.identity_service.dto.auth.ForgotPasswordRequest;
import vn.rikkeijb.renti.identity_service.dto.auth.ResetPasswordRequest;
import vn.rikkeijb.renti.identity_service.entity.PasswordResetToken;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.event.EventRoutingKeys;
import vn.rikkeijb.renti.identity_service.event.PasswordResetRequestedEvent;
import vn.rikkeijb.renti.identity_service.repository.PasswordResetTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.RefreshTokenRepository;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final Duration tokenTtl;
    private final Duration resendCooldown;

    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository,
                                RefreshTokenRepository refreshTokenRepository,
                                PasswordEncoder passwordEncoder,
                                ApplicationEventPublisher events,
                                Clock clock,
                                @Value("${app.password-reset.token-ttl}") Duration tokenTtl,
                                @Value("${app.password-reset.resend-cooldown}") Duration resendCooldown) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.clock = clock;
        this.tokenTtl = tokenTtl;
        this.resendCooldown = resendCooldown;
    }

    /** Luôn kết thúc im lặng: controller trả 202 dù email có tồn tại hay không */
    @Transactional
    public void requestReset(ForgotPasswordRequest request) {
        Optional<User> found = userRepository.findByEmailNormalized(request.email());
        if (found.isEmpty() || found.get().isLocked()) {
            log.debug("Bỏ qua yêu cầu đặt lại mật khẩu: tài khoản không tồn tại hoặc bị khóa");
            return;
        }
        User user = found.get();
        Instant now = clock.instant();

        boolean inCooldown = tokenRepository.findFirstByUser_IdOrderByCreatedAtDesc(user.getId())
                .map(last -> now.isBefore(last.getCreatedAt().plus(resendCooldown)))
                .orElse(false);
        if (inCooldown) {
            log.debug("Bỏ qua yêu cầu đặt lại mật khẩu của user {}: chưa hết thời gian chờ", user.getId());
            return;
        }

        tokenRepository.invalidateAllUnused(user.getId(), now);
        String rawToken = SecureTokens.newToken();
        Instant expiresAt = now.plus(tokenTtl);
        tokenRepository.save(new PasswordResetToken(user, SecureTokens.sha256Hex(rawToken), expiresAt, now));

        PasswordResetRequestedEvent payload = new PasswordResetRequestedEvent(
                String.valueOf(SnowflakeIdGenerator.nextId()), now,
                String.valueOf(user.getId()), user.getEmail(), user.getFullName(),
                rawToken, expiresAt);
        events.publishEvent(new OutboundEvent(EventRoutingKeys.PASSWORD_RESET_REQUESTED, payload));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        Instant now = clock.instant();
        PasswordResetToken token = tokenRepository.findByTokenHash(SecureTokens.sha256Hex(request.token()))
                .filter(t -> !t.isUsed())
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN",
                        "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã được sử dụng"));
        if (token.isExpired(now)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "RESET_TOKEN_EXPIRED",
                    "Liên kết đặt lại mật khẩu đã hết hạn, vui lòng yêu cầu lại");
        }

        User user = token.getUser();
        if (user.isLocked()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", "Tài khoản đã bị khóa");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SAME_AS_OLD_PASSWORD",
                    "Mật khẩu mới phải khác mật khẩu cũ");
        }

        user.changePassword(passwordEncoder.encode(request.newPassword()));
        user.activateIfUnverified();
        token.markUsed(now);
        tokenRepository.invalidateAllUnused(user.getId(), now);
        refreshTokenRepository.revokeAllByUserId(user.getId()); // Đăng xuất khỏi mọi thiết bị
    }
}