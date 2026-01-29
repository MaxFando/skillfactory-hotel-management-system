# API Gateway

## Что это

Это входная точка для всех запросов. Вместо того чтобы обращаться напрямую к каждому сервису, клиент обращается только к Gateway, а он уже перенаправляет запрос куда надо.

## Зачем нужен

- Клиенту не нужно знать адреса всех сервисов
- Можно добавить общую логику (логирование, авторизация)
- Упрощает CORS настройки
- Скрывает внутреннюю архитектуру

## Как работает

Gateway использует Spring Cloud Gateway для маршрутизации:
- `/auth/**` → Auth Service
- `/api/hotels/**` → Hotel Service  
- `/api/bookings/**` → Booking Service

Адреса сервисов получает из Eureka.

## Конфигурация

В GatewayConfig.java настраиваются маршруты:

```java
@Bean
public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
    return builder.routes()
        .route("auth-service", r -> r.path("/auth/**")
            .uri("lb://auth-service"))
        .build();
}
```

`lb://` означает что адрес будет получен из Eureka (load balancing).

## CORS

Настроил CORS чтобы можно было делать запросы из браузера:

```java
@Configuration
public class CorsConfig {
    @Bean
    public CorsWebFilter corsWebFilter() {
        // разрешаем все origins
    }
}
```

## Запуск

```bash
cd api-gateway
mvn spring-boot:run
```

Доступен на http://localhost:8080

## Примеры запросов

```bash
# Регистрация (пройдет через Gateway к Auth Service)
curl -X POST http://localhost:8080/auth/register

# Получить отели (пройдет к Hotel Service)
curl http://localhost:8080/api/hotels
```
