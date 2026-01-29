package com.skillfactory.hotel.auth.exception;

/**
 * Исключение при ненайденном ресурсе
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
