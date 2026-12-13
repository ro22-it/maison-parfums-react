package ru.maisonparfums.common;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль"),
    AUTH_EMAIL_EXISTS(HttpStatus.CONFLICT, "Email уже зарегистрирован"),
    PERFUME_NOT_FOUND(HttpStatus.NOT_FOUND, "Аромат не найден"),
    STOCK_INSUFFICIENT(HttpStatus.CONFLICT, "Недостаточно товара на складе"),
    STOCK_EXPIRED(HttpStatus.CONFLICT, "Доступна только просроченная партия"),
    STOCK_RESTORE_UNAVAILABLE(HttpStatus.CONFLICT, "Нельзя восстановить остаток этого заказа"),
    PRICE_UNAVAILABLE(HttpStatus.CONFLICT, "Для аромата пока нет цены"),
    ORDER_INVALID_STATUS(HttpStatus.CONFLICT, "Недопустимый переход статуса заказа"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Недостаточно прав"),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Проверьте поля запроса"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Ресурс не найден"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Требуется авторизация"),
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "Некорректный запрос");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
