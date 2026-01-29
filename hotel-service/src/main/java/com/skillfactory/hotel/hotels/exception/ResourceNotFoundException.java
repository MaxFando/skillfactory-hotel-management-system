package com.skillfactory.hotel.hotels.exception;

/**
 * Исключение при ненайденном ресурсе
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
