package com.skillfactory.booking.exception;

/**
 * Исключение - номер недоступен
 */
public class RoomNotAvailableException extends RuntimeException {
    public RoomNotAvailableException(String message) {
        super(message);
    }
}
