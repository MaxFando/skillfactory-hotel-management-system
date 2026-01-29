package com.skillfactory.hotel.gateway.config;

import com.skillfactory.hotel.gateway.filter.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Конфигурация маршрутизации для API Gateway.
 * Все запросы проходят через JWT фильтр, кроме публичных эндпойнтов.
 */
@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Auth Service - публичные эндпойнты (без JWT)
                .route("auth-public", r -> r
                        .path("/auth/register", "/auth/login")
                        .uri("lb://auth-service"))
                
                // Auth Service - защищённые эндпойнты
                .route("auth-protected", r -> r
                        .path("/auth/**")
                        .filters(f -> f.filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri("lb://auth-service"))
                
                // Hotel Service - публичные эндпойнты (просмотр отелей/номеров)
                .route("hotel-public", r -> r
                        .path("/api/hotels", "/api/hotels/**", "/api/rooms", "/api/rooms/recommend")
                        .filters(f -> f.filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri("lb://hotel-service"))
                
                // Hotel Service - административные эндпойнты
                .route("hotel-admin", r -> r
                        .path("/api/rooms/**")
                        .filters(f -> f.filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri("lb://hotel-service"))
                
                // Booking Service - все эндпойнты требуют аутентификации
                .route("booking", r -> r
                        .path("/api/bookings/**")
                        .filters(f -> f.filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri("lb://booking-service"))
                
                .build();
    }
}
