package vn.rikkeijb.renti.identity_service.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record VerifyEmailRequest(@NotBlank(message = "Thiếu token xác thực") String token) {
}