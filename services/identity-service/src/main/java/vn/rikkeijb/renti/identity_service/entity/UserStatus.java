package vn.rikkeijb.renti.identity_service.entity;

/** Trạng thái tài khoản. Giá trị phải khớp ràng buộc ck_users_status trong Flyway V1. */
public enum UserStatus {
    /** Vừa đăng ký, chưa xác thực email */
    UNVERIFIED,
    ACTIVE,
    /** Bị Admin khóa: không đăng nhập được, refresh token bị đóng băng */
    LOCKED
}