# Auth Service

## Назначение

Отвечает за регистрацию, вход и управление пользователями. Выдает JWT токены для доступа к защищенным endpoints.

## Функционал

- Регистрация новых пользователей
- Вход (выдача JWT токена)
- Управление пользователями (для админов)
- Роли: USER (обычный юзер) и ADMIN (может все)

Пароли хранятся в зашифрованном виде через BCrypt. JWT токен действует 1 час.

## Структура БД

```sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,  -- BCrypt hash
    email VARCHAR(100) UNIQUE NOT NULL,
    role VARCHAR(20) NOT NULL,       -- USER или ADMIN
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## API Endpoints

```bash
POST /auth/register - регистрация
POST /auth/login - вход (получить токен)
GET /auth/users - список пользователей (только ADMIN)
PUT /auth/users/{id} - обновить пользователя (ADMIN)
DELETE /auth/users/{id} - удалить (ADMIN)
```

## Примеры

### Регистрация

```bash
curl -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "test",
    "email": "test@test.com",
    "password": "password123"
  }'
```

### Вход

```bash
curl -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "test",
    "password": "password123"
  }'
```

Ответ:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "test",
  "role": "USER"
}
```

## JWT токен

Токен содержит:
- username
- role
- срок действия (1 час)

Подписывается секретным ключом из .env файла.

## Безопасность

- Пароли не хранятся в открытом виде
- BCrypt с 10 раундами хеширования
- При регистрации проверяется что username/email уникальные
- Минимальная длина пароля - 3 символа (можно увеличить в @Size аннотации)

## Запуск

Сначала нужна БД:

```bash
docker run --name auth-db \
  -e POSTGRES_DB=auth_db \
  -e POSTGRES_USER=auth_user \
  -e POSTGRES_PASSWORD=auth_password_2026 \
  -p 5432:5432 -d postgres:15-alpine
```

Потом сервис:

```bash
cd auth-service
mvn spring-boot:run
```
