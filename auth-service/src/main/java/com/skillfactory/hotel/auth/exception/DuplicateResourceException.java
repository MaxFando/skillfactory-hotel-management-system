package com.skillfactory.hotel.auth.exception;

/**
 * Исключение при попытке создания дубликата ресурса
 */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
