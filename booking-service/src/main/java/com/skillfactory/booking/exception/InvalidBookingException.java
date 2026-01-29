package com.skillfactory.booking.exception;

/**
 * Исключение - некорректный запрос
 */
public class InvalidBookingException extends RuntimeException {
    public InvalidBookingException(String message) {
        super(message);
    }
}
