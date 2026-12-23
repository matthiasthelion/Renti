package vn.rikkeijb.renti.identity_service.dto.auth;

import jakarta.validation.constraints.NotBlank;

/** Dùng chung cho /auth/refresh và /auth/logout */
public record RefreshTokenRequest(@NotBlank(message = "Thiếu refresh token") String refreshToken) {
}