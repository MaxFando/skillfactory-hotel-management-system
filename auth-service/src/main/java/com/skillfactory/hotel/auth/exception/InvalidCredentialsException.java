package com.skillfactory.hotel.auth.exception;

/**
 * Исключение при неверных учётных данных
 */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException(String message) {
        super(message);
    }
}
