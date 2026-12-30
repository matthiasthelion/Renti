package vn.rikkeijb.renti.house_service.event;

import java.time.Instant;

/**
 * Admin vừa duyệt hoặc từ chối một tin đăng. notification-service dùng để báo cho chủ trọ.
 * Id dạng chuỗi (Snowflake vượt 2^53); decision là APPROVED hoặc REJECTED; reason chỉ có khi REJECTED.
 */
public record ListingReviewedEvent(
        String eventId,
        Instant occurredAt,
        String roomId,
        String boardingHouseId,
        String landlordId,
        String roomTitle,
        String decision,
        String reason,
        String reviewedBy) {
}