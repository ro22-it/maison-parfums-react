package ru.maisonparfums.auth;

public record AuthResponse(Long id, String email, String displayName, String role, String token) {
}
