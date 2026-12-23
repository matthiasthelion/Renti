package vn.rikkeijb.renti.identity_service.dto.auth;

public record LoginResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, UserSummary user) {
}