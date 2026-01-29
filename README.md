# Система бронирования отелей

## О проекте

Основная идея - разделить функционал на несколько независимых сервисов, которые общаются между собой. Использовал Spring Cloud для связи между сервисами и Docker для развертывания.

## Что реализовано

Проект состоит из 5 микросервисов:

**Eureka Server** - сервис регистрации, через него сервисы находят друг друга

**API Gateway** - единая точка входа, перенаправляет запросы к нужным сервисам

**Auth Service** - регистрация и авторизация пользователей через JWT токены

**Hotel Service** - управление отелями и номерами, проверка доступности

**Booking Service** - создание бронирований, связывается с Hotel Service для подтверждения

Каждый сервис (кроме Eureka и Gateway) имеет свою отдельную БД PostgreSQL.

## Используемые технологии

- Spring Boot 3.2.2
- Spring Cloud (Eureka, Gateway, Feign)
- PostgreSQL 15
- JWT для авторизации
- MapStruct для маппинга
- Docker и Docker Compose
- Maven

## Основной функционал

**Для обычных пользователей:**
- Регистрация и вход
- Просмотр отелей и номеров
- Бронирование номеров
- Просмотр своих бронирований
- Отмена бронирования

**Для админов:**
- Все то же + управление отелями/номерами/пользователями
- Просмотр статистики

## Интересные моменты реализации

### Алгоритм рекомендаций номеров

Сделал простой алгоритм для равномерной загрузки номеров. В таблице rooms есть поле times_booked, которое считает сколько раз номер бронировали. Когда пользователь ищет номер, система сначала показывает те, что меньше всего бронировали. Так износ мебели и техники распределяется равномерно.

### Saga паттерн для бронирования

Самая сложная часть - это согласованность между Booking Service и Hotel Service. Использовал упрощенный Saga паттерн:

1. Booking Service создает запись со статусом PENDING
2. Через Feign Client отправляет запрос в Hotel Service на подтверждение
3. Если успешно - статус меняется на CONFIRMED
4. Если ошибка - статус FAILED и при необходимости компенсация (освобождение номера)

Добавил Resilience4j для retry - если Hotel Service временно недоступен, запрос повторится 3 раза с задержкой.

### Идемпотентность

Чтобы избежать дубликатов при повторных запросах (например, при сетевых ошибках), использовал requestId. Если запрос с таким же requestId уже обработан, просто возвращаем сохраненный результат.

## Структура БД

### Auth Service (auth_db)

```sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Hotel Service (hotel_db)

```sql
CREATE TABLE hotels (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(50) NOT NULL,
    rating DECIMAL(2,1)
);

CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    hotel_id BIGINT REFERENCES hotels(id),
    room_number VARCHAR(10) NOT NULL,
    room_type VARCHAR(50) NOT NULL,
    price_per_night DECIMAL(10,2) NOT NULL,
    available BOOLEAN DEFAULT TRUE,
    times_booked INT DEFAULT 0
);

CREATE TABLE room_availability (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT REFERENCES rooms(id),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    booking_id BIGINT NOT NULL,
    request_id VARCHAR(255) UNIQUE NOT NULL,
    status VARCHAR(20) NOT NULL
);
```

### Booking Service (booking_db)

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
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## API Endpoints

### Auth Service (через Gateway: /auth/*)

```bash
POST /auth/register - регистрация
POST /auth/login - вход (получение JWT)
GET /auth/users - список пользователей (ADMIN)
```

### Hotel Service (через Gateway: /api/hotels/*, /api/rooms/*)

```bash
GET /api/hotels - список отелей
POST /api/hotels - создать отель (ADMIN)
GET /api/rooms - доступные номера с фильтрами
GET /api/rooms/recommend - рекомендованные номера
POST /api/rooms - создать номер (ADMIN)
```

### Booking Service (через Gateway: /api/bookings/*)

```bash
POST /api/bookings - создать бронирование
GET /api/bookings/my - мои бронирования
DELETE /api/bookings/{id} - отменить бронирование
```

## Как запустить

### Через Docker Compose (рекомендуется)

```bash
# Запуск всех сервисов
docker-compose up -d

# Просмотр логов
docker-compose logs -f

# Остановка
docker-compose down
```

Сервисы будут доступны:
- API Gateway: http://localhost:8080
- Eureka Dashboard: http://localhost:8761


## Примеры использования

### 1. Регистрация пользователя

```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "password123"
  }'
```

### 2. Вход

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123"
  }'
```

Ответ: `{"token": "eyJhbGc..."}`

### 3. Получить список отелей

```bash
curl http://localhost:8080/api/hotels
```

### 4. Создать бронирование

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{
    "roomId": 1,
    "hotelId": 1,
    "startDate": "2026-02-01",
    "endDate": "2026-02-05"
  }'
```