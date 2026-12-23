package vn.rikkeijb.renti.identity_service.dto.auth;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
}