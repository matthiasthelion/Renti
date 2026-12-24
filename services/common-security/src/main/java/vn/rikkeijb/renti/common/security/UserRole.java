package vn.rikkeijb.renti.common.security;

/** Trùng tên với Role của identity-service, vì giá trị đi qua JWT và header X-User-Role */
public enum UserRole {
    TENANT, LANDLORD, ADMIN
}