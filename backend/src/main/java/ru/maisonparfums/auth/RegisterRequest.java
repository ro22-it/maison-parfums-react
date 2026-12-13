package ru.maisonparfums.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email обязателен") @Email(message = "Некорректный email") String email,
        @NotBlank(message = "Пароль обязателен") @Size(min = 8, max = 72, message = "Пароль должен быть от 8 до 72 символов") String password,
        @NotBlank(message = "Имя обязательно") @Size(max = 255) String displayName) {
}
