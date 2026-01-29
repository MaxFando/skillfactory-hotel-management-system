# Eureka Server

## Что это

Это Service Registry - место где регистрируются все сервисы. Работает как телефонная книга - когда Booking Service хочет обратиться к Hotel Service, он спрашивает у Eureka где тот находится.

## Зачем нужен

В микросервисной архитектуре сервисы не знают адреса друг друга напрямую. Eureka решает эту проблему:
- Все сервисы при старте регистрируются в Eureka
- Когда нужно обратиться к другому сервису, спрашиваем у Eureka его адрес
- Если сервис упал, Eureka это видит и не отдает его адрес

## Как работает

Каждый сервис отправляет heartbeat каждые 30 секунд. Если heartbeat не пришел, Eureka помечает сервис как недоступный.

## Dashboard

Есть веб интерфейс на http://localhost:8761 где видно все зарегистрированные сервисы.

## Конфигурация

В application.yml указываем что это Eureka Server:

```yaml
eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

## Запуск

```bash
cd eureka-server
mvn spring-boot:run
```

Или через Docker Compose в корне проекта.

## Проверка

Открыть http://localhost:8761 в браузере. Должна открыться страница с надписью "Eureka" и список сервисов (если они уже запущены).

## Использование

Другие сервисы подключаются к Eureka добавив в pom.xml:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

И указав в application.yml адрес Eureka:

```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
```
