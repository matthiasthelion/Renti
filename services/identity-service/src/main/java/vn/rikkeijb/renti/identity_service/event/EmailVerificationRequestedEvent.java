package vn.rikkeijb.renti.identity_service.event;

import java.time.Instant;

/**
 * Nội dung sự kiện để notification-service gửi email xác thực.
 * Mọi ID dạng chuỗi, vì Snowflake ID vượt giới hạn số nguyên an toàn của JavaScript.
 * verificationToken là token gốc, chỉ đi qua RabbitMQ nội bộ; database chỉ lưu mã băm.
 */
public record EmailVerificationRequestedEvent(
        String eventId,
        Instant occurredAt,
        String userId,
        String email,
        String fullName,
        String role,
        String verificationToken,
        Instant tokenExpiresAt) {
}