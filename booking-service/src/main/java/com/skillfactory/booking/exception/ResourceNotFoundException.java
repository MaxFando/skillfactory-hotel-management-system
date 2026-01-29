package com.skillfactory.booking.exception;

/**
 * Исключение - ресурс не найден
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
