package com.skillfactory.hotel.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API Gateway - точка входа для всех клиентских запросов.
 * 
 * Функции:
 * - Маршрутизация запросов к микросервисам через Eureka
 * - Валидация JWT токенов
 * - CORS конфигурация
 * - Rate limiting (опционально)
 * 
 * Доступ: http://localhost:8080
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
