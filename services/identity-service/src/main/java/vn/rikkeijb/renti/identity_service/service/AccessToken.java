package vn.rikkeijb.renti.identity_service.service;

public record AccessToken(String value, long expiresInSeconds) {
}