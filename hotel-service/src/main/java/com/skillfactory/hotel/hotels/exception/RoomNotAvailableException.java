package com.skillfactory.hotel.hotels.exception;

/**
 * Исключение при конфликте бронирования
 */
public class RoomNotAvailableException extends RuntimeException {
    public RoomNotAvailableException(String message) {
        super(message);
    }
}
