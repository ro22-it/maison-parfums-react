-- Flyway выполняет эту миграцию только на сервере и до запуска API.
DO $guard$
DECLARE
    secret_hash text := '${managerhash}';
BEGIN
    IF secret_hash !~ '^\$2[aby]\$(1[0-9]|2[0-9]|3[01])\$[./A-Za-z0-9]{53}$' THEN
        RAISE EXCEPTION 'Требуется BCrypt-хеш пароля менеджера';
    END IF;
    UPDATE users SET password_hash = secret_hash
    WHERE email = 'manager@maison.test' AND role = 'MANAGER';
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Не найдена учётная запись менеджера';
    END IF;
END
$guard$;
