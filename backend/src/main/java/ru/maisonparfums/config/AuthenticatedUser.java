package ru.maisonparfums.config;

public record AuthenticatedUser(Long id, String email, String role) {
}
