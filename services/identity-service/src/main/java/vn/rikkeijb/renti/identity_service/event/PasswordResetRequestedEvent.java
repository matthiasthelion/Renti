package vn.rikkeijb.renti.identity_service.event;

import java.time.Instant;

/** notification-service dùng để gửi email chứa link {FRONTEND_URL}/reset-password?token=... */
public record PasswordResetRequestedEvent(
        String eventId,
        Instant occurredAt,
        String userId,
        String email,
        String fullName,
        String resetToken,
        Instant tokenExpiresAt) {
}