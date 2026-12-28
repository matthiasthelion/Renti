package vn.rikkeijb.renti.common.security;

/** Người dùng của request hiện tại. Lấy trong controller bằng @AuthenticationPrincipal CurrentUser user */
public record CurrentUser(Long id, UserRole role) {
}