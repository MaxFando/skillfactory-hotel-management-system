# Hotel Service

## Назначение

Управляет отелями и номерами. Проверяет доступность номеров для бронирования.

## Основной функционал

- Создание/редактирование отелей и номеров (для админов)
- Просмотр списка отелей
- Поиск свободных номеров по датам
- Рекомендации номеров (алгоритм равномерной загрузки)
- Подтверждение бронирования для Booking Service

## Алгоритм рекомендаций

В таблице rooms есть счетчик times_booked. При поиске номеров возвращаются сначала те, что меньше бронировали. Так номера изнашиваются равномерно.

## Технологии

- Spring Boot 3.2.2
- Spring Data JPA
- PostgreSQL
- MapStruct
- Lombok
- Java 17

## Порты

- **Локальная разработка:** 8082
- **Docker:** 8082

## API Endpoints

### Управление отелями

| Метод  | Endpoint          | Роль  | Описание                 |
|--------|-------------------|-------|--------------------------|
| GET    | /api/hotels       | USER  | Список всех отелей       |
| GET    | /api/hotels/{id}  | USER  | Получить отель по ID     |
| POST   | /api/hotels       | ADMIN | Создать новый отель      |
| PUT    | /api/hotels/{id}  | ADMIN | Обновить отель           |
| DELETE | /api/hotels/{id}  | ADMIN | Удалить отель            |

### Управление номерами

| Метод  | Endpoint                             | Роль     | Описание                              |
|--------|--------------------------------------|----------|---------------------------------------|
| GET    | /api/rooms                           | USER     | Доступные номера (с фильтрами)        |
| GET    | /api/rooms/recommend                 | USER     | Рекомендованные номера                |
| GET    | /api/rooms/{id}                      | USER     | Получить номер по ID                  |
| POST   | /api/rooms                           | ADMIN    | Создать номер                         |
| PUT    | /api/rooms/{id}                      | ADMIN    | Обновить номер                        |
| DELETE | /api/rooms/{id}                      | ADMIN    | Удалить номер                         |
| POST   | /api/rooms/{id}/confirm-availability | INTERNAL | Подтвердить доступность (Saga)        |
| POST   | /api/rooms/{id}/release              | INTERNAL | Снять блокировку (компенсация)        |
| GET    | /api/rooms/statistics                | ADMIN    | Статистика загруженности              |

## Структура базы данных

### Таблица hotels
```sql
CREATE TABLE hotels (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(50) NOT NULL,
    rating DECIMAL(2,1),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Таблица rooms
```sql
CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT NOT NULL,
    room_number VARCHAR(10) NOT NULL,
    room_type VARCHAR(50) NOT NULL,
    price_per_night DECIMAL(10,2) NOT NULL,
    available BOOLEAN DEFAULT TRUE,
    times_booked INT DEFAULT 0,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(hotel_id, room_number)
);
```

### Таблица room_availability
```sql
CREATE TABLE room_availability (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    booking_id BIGINT NOT NULL,
    request_id VARCHAR(255) UNIQUE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## Алгоритм рекомендаций

Возвращает свободные номера, отсортированные по `times_booked` (по возрастанию):

```sql
SELECT r FROM Room r
WHERE r.hotelId = :hotelId
AND r.available = true
AND r.id NOT IN (занятые на даты)
ORDER BY r.timesBooked ASC, r.id ASC
```

Это обеспечивает равномерную загрузку номеров.

## Saga Pattern Support

### Подтверждение доступности

```bash
POST /api/rooms/5/confirm-availability
Content-Type: application/json

{
  "startDate": "2026-02-01",
  "endDate": "2026-02-05",
  "bookingId": 123,
  "requestId": "booking-123-uuid"
}
```

**Что происходит:**
1. Проверка идемпотентности по `requestId`
2. Проверка существования номера
3. Проверка операционной доступности (`available = true`)
4. Проверка пересечения дат
5. Создание записи `RoomAvailability` со статусом `CONFIRMED`
6. Увеличение `times_booked`

### Компенсация (release)

```bash
POST /api/rooms/5/release?requestId=booking-123-uuid
```

**Что происходит:**
1. Удаление записи `RoomAvailability`
2. Уменьшение `times_booked`

## Примеры запросов

### 1. Создать отель

```bash
curl -X POST http://localhost:8082/api/hotels \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Grand Hotel",
    "address": "123 Main St",
    "city": "New York",
    "rating": 4.5
  }'
```

### 2. Создать номер

```bash
curl -X POST http://localhost:8082/api/rooms \
  -H "Content-Type: application/json" \
  -d '{
    "hotelId": 1,
    "roomNumber": "101",
    "roomType": "DOUBLE",
    "pricePerNight": 150.00,
    "available": true
  }'
```

### 3. Поиск доступных номеров

```bash
curl -X GET "http://localhost:8082/api/rooms?hotelId=1&startDate=2026-02-01&endDate=2026-02-05&minPrice=100&maxPrice=200"
```

### 4. Рекомендованные номера

```bash
curl -X GET "http://localhost:8082/api/rooms/recommend?hotelId=1&startDate=2026-02-01&endDate=2026-02-05"
```

### 5. Статистика

```bash
curl -X GET http://localhost:8082/api/rooms/statistics
```

## Конфигурация

### application.yml (локальный)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/hotel_db
    username: hotel_user
    password: hotel_password_2026
```

## Запуск

### Локально

```bash
# Запустить PostgreSQL
docker run --name hotel-db \
  -e POSTGRES_DB=hotel_db \
  -e POSTGRES_USER=hotel_user \
  -e POSTGRES_PASSWORD=hotel_password_2026 \
  -p 5433:5432 -d postgres:15-alpine

# Запустить Hotel Service
cd hotel-service
mvn spring-boot:run
```

### Docker

```bash
docker build -t hotel-booking/hotel-service:latest .
```

## Тестирование

```bash
mvn test

# Health check
curl http://localhost:8082/actuator/health
```

## Идемпотентность

Все операции с `requestId` идемпотентны:
- Повторный вызов с тем же `requestId` вернёт кешированный результат
- Не создаются дубликаты записей
- Безопасно для retry логики

## Интеграция

- **Eureka Client** - регистрируется в Eureka Server
- **Booking Service** использует эти endpoints через Feign Client
- **API Gateway** маршрутизирует `/api/hotels/**` и `/api/rooms/**`
