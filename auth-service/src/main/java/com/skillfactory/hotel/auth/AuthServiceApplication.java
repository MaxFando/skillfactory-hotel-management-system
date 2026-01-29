package com.skillfactory.hotel.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Auth Service - сервис аутентификации и управления пользователями.
 * 
 * Функции:
 * - Регистрация новых пользователей
 * - Аутентификация и генерация JWT токенов
 * - CRUD операции с пользователями (для ADMIN)
 * - Валидация токенов
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
