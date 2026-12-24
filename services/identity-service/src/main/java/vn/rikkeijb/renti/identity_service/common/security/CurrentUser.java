package vn.rikkeijb.renti.identity_service.common.security;

import vn.rikkeijb.renti.identity_service.entity.Role;

/** Người dùng của request hiện tại, lấy từ header X-User-Id, X-User-Role do Gateway gắn */
public record CurrentUser(Long id, Role role) {
}