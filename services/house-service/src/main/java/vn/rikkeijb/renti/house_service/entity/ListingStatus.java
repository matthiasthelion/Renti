package vn.rikkeijb.renti.house_service.entity;

/** Trạng thái tin đăng: DRAFT → PENDING (chủ trọ gửi duyệt) → APPROVED / REJECTED (Admin) */
public enum ListingStatus {
    DRAFT, PENDING, APPROVED, REJECTED
}