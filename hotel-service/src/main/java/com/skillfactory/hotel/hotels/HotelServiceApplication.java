package com.skillfactory.hotel.hotels;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Hotel Service - управление отелями и номерами.
 * 
 * Функции:
 * - CRUD операции с отелями и номерами
 * - Поиск доступных номеров с фильтрацией
 * - Алгоритм рекомендаций (сортировка по times_booked)
 * - Подтверждение/снятие блокировки номеров для Saga
 * - Статистика загруженности
 */
@SpringBootApplication
@EnableDiscoveryClient
public class HotelServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelServiceApplication.class, args);
    }
}
