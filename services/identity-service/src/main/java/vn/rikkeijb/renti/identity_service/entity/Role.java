package vn.rikkeijb.renti.identity_service.entity;

/** Vai trò của tài khoản. Giá trị phải khớp ràng buộc ck_users_role trong Flyway V1. */
public enum Role {
    TENANT,
    LANDLORD,
    ADMIN
}