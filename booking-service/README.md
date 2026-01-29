# Booking Service

## Назначение

Обрабатывает бронирования номеров. Связывается с Hotel Service для проверки и подтверждения доступности.

## Основной функционал

- Создание бронирования
- Просмотр своих бронирований
- Отмена бронирования
- Просмотр всех бронирований (для админов)

## Saga паттерн

Самая интересная часть - это взаимодействие с Hotel Service:

1. Создаю запись бронирования со статусом PENDING
2. Вызываю Hotel Service через Feign Client для подтверждения
3. Если успешно - меняю статус на CONFIRMED
4. Если ошибка - FAILED и освобождаю номер

Использовал Resilience4j для повторных попыток если Hotel Service временно недоступен.

## Технологии

- Spring Boot 3.2.2
- Spring Cloud OpenFeign
- Resilience4j (Retry)
- Spring Data JPA
- PostgreSQL
- MapStruct
- Java 17

## Порты

- **Локальная разработка:** 8083
- **Docker:** 8083

## API Endpoints

| Метод  | Endpoint          | Роль  | Описание                      |
|--------|-------------------|-------|-------------------------------|
| POST   | /api/bookings     | USER  | Создать бронирование (Saga)   |
| GET    | /api/bookings/my  | USER  | Мои бронирования              |
| GET    | /api/bookings/{id}| USER  | Получить бронирование         |
| DELETE | /api/bookings/{id}| USER  | Отменить бронирование         |
| GET    | /api/bookings     | ADMIN | Все бронирования (админ)      |

## Saga Pattern Flow

### 1. Создание бронирования

```
Client → Booking Service → Hotel Service
  ↓            ↓                 ↓
Request    Create PENDING    Confirm Availability
           ↓                 ↓
           Update CONFIRMED  Lock Room + Increment times_booked
           ↓
           Return Success
```

**Шаги:**
1. Валидация запроса (даты, длительность)
2. Получение информации о номере через Feign
3. Расчёт стоимости (`price_per_night × nights`)
4. Создание записи со статусом **PENDING**
5. Вызов `POST /api/rooms/{id}/confirm-availability`
6. При успехе: статус → **CONFIRMED**
7. При ошибке: статус → **FAILED** + причина

### 2. Компенсация (отмена)

```
Client → Booking Service → Hotel Service
  ↓            ↓                 ↓
Cancel     Check Status      Release Room
Request    ↓                 ↓
           Update CANCELLED  Unlock + Decrement times_booked
           ↓
           Return Success
```

**Шаги:**
1. Проверка прав доступа (`userId`)
2. Проверка статуса (нельзя отменить FAILED/CANCELLED)
3. Вызов `POST /api/rooms/{id}/release?requestId=...`
4. Обновление статуса → **CANCELLED**

## Структура базы данных

### Таблица bookings

```sql
CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    hotel_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    total_price DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    request_id VARCHAR(255) UNIQUE NOT NULL,
    failure_reason TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_booking_user_id ON bookings(user_id);
CREATE INDEX idx_booking_room_id ON bookings(room_id);
CREATE INDEX idx_booking_status ON bookings(status);
CREATE UNIQUE INDEX idx_booking_request_id ON bookings(request_id);
```

### Статусы бронирования

| Статус    | Описание                                  |
|-----------|-------------------------------------------|
| PENDING   | Создано, ожидает подтверждения Hotel      |
| CONFIRMED | Подтверждено Hotel Service                |
| FAILED    | Не удалось подтвердить (Hotel недоступен) |
| CANCELLED | Отменено пользователем                    |

## Примеры запросов

### 1. Создать бронирование

```bash
curl -X POST http://localhost:8083/api/bookings \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{
    "roomId": 5,
    "hotelId": 1,
    "startDate": "2026-02-01",
    "endDate": "2026-02-05",
    "requestId": "booking-uuid-12345"
  }'
```

**Response (201 Created):**
```json
{
  "id": 1,
  "userId": 1,
  "roomId": 5,
  "hotelId": 1,
  "startDate": "2026-02-01",
  "endDate": "2026-02-05",
  "totalPrice": 600.00,
  "status": "CONFIRMED",
  "requestId": "booking-uuid-12345",
  "createdAt": "2026-01-29T10:30:00"
}
```

### 2. Получить мои бронирования

```bash
curl -X GET http://localhost:8083/api/bookings/my \
  -H "X-User-Id: 1"
```

### 3. Отменить бронирование

```bash
curl -X DELETE http://localhost:8083/api/bookings/1 \
  -H "X-User-Id: 1"
```

## Resilience4j Configuration

### Retry Policy

```yaml
resilience4j:
  retry:
    instances:
      hotelService:
        max-attempts: 3
        wait-duration: 1s
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
```

**Поведение:**
- 1-я попытка: сразу
- 2-я попытка: через 1 сек
- 3-я попытка: через 2 сек
- Повтор только для 503, 500, ConnectException

### Fallback

При исчерпании retry вызывается `createBookingFallback`:
```java
throw new RoomNotAvailableException(
    "Hotel service is temporarily unavailable. Please try again later."
);
```

## Feign Client Integration

### Hotel Service Client

```java
@FeignClient(name = "hotel-service", path = "/api/rooms")
public interface HotelServiceClient {
    @GetMapping("/{roomId}")
    RoomDto getRoomById(@PathVariable Long roomId);
    
    @PostMapping("/{roomId}/confirm-availability")
    AvailabilityResponse confirmAvailability(...);
    
    @PostMapping("/{roomId}/release")
    void releaseRoom(@PathVariable Long roomId, @RequestParam String requestId);
}
```

**Service Discovery:**
- `hotel-service` резолвится через Eureka
- Автоматический Load Balancing (если несколько инстансов)
- Circuit Breaker для защиты от каскадных сбоев

## Идемпотентность

### Защита от дублирования

```java
if (bookingRepository.existsByRequestId(requestId)) {
    return bookingRepository.findByRequestId(requestId);
}
```

**Случаи использования:**
- Повторный запрос при таймауте
- Retry логика на клиенте
- Сетевые сбои

**Важно:** Клиент должен сохранять `requestId` и использовать его при retry.

## Конфигурация

### application.yml (локальный)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5434/booking_db
    username: booking_user
    password: booking_password_2026
```

⚠️ **Важно:** PostgreSQL работает на порту **5434**

## Запуск

### Локально

```bash
# Запустить PostgreSQL
docker run --name booking-db \
  -e POSTGRES_DB=booking_db \
  -e POSTGRES_USER=booking_user \
  -e POSTGRES_PASSWORD=booking_password_2026 \
  -p 5434:5432 -d postgres:15-alpine

# Убедитесь что запущены Eureka и Hotel Service

# Запустить Booking Service
cd booking-service
mvn spring-boot:run
```

### Docker

```bash
docker build -t hotel-booking/booking-service:latest .
```

## Тестирование

```bash
mvn test

# Health check
curl http://localhost:8083/actuator/health
```

## Обработка ошибок

### Типы исключений

| Исключение              | HTTP Код | Описание                    |
|-------------------------|----------|-----------------------------|
| ResourceNotFoundException| 404      | Booking/Room не найден      |
| RoomNotAvailableException| 409      | Номер недоступен            |
| InvalidBookingException  | 400      | Некорректный запрос         |
| FeignException           | varies   | Ошибка связи с Hotel Service|

### Пример ошибки

```json
{
  "status": 409,
  "message": "Room is already booked for the selected dates",
  "timestamp": "2026-01-29T10:30:00"
}
```

## Интеграция

- **Eureka Client** - регистрируется в Service Registry
- **Hotel Service** - вызовы через Feign Client
- **API Gateway** - маршрутизация `/api/bookings/**`

### Actuator Endpoints

- `/actuator/health` - состояние сервиса
- `/actuator/metrics` - метрики
- `/actuator/retries` - статистика retry
- `/actuator/circuitbreakers` - состояние Circuit Breaker
