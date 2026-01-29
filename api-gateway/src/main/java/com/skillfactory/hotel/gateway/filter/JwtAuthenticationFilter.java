package com.skillfactory.hotel.gateway.filter;

import com.skillfactory.hotel.gateway.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Фильтр для проверки JWT токенов в запросах.
 * Извлекает токен из заголовка Authorization и добавляет информацию о пользователе в заголовки запроса.
 */
@Slf4j
@Component
public class JwtAuthenticationFilter extends AbstractGatewayFilterFactory<JwtAuthenticationFilter.Config> {

    private final JwtUtil jwtUtil;

     public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        super(Config.class);
        this.jwtUtil = jwtUtil;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            
            // Пропускаем публичные эндпойнты
            String path = request.getPath().toString();
            if (isPublicPath(path)) {
                return chain.filter(exchange);
            }

            // Извлекаем токен из заголовка Authorization
            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("Missing or invalid Authorization header for path: {}", path);
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
            }

            String token = authHeader.substring(7);

            try {
                // Валидируем токен
                if (!jwtUtil.validateToken(token)) {
                    log.warn("Invalid JWT token for path: {}", path);
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid JWT token");
                }

                // Извлекаем информацию из токена
                String username = jwtUtil.extractUsername(token);
                String userId = jwtUtil.extractUserId(token);
                String role = jwtUtil.extractRole(token);

                // Добавляем информацию о пользователе в заголовки для backend сервисов
                ServerHttpRequest modifiedRequest = request.mutate()
                        .header("X-User-Id", userId)
                        .header("X-Username", username)
                        .header("X-User-Role", role)
                        .build();

                log.debug("Authenticated user: {} (ID: {}, Role: {}) for path: {}", username, userId, role, path);

                return chain.filter(exchange.mutate().request(modifiedRequest).build());

            } catch (Exception e) {
                log.error("Error processing JWT token: {}", e.getMessage());
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid JWT token");
            }
        };
    }

    /**
     * Проверяет, является ли путь публичным (не требует аутентификации)
     */
    private boolean isPublicPath(String path) {
        return path.equals("/auth/register") || 
               path.equals("/auth/login") ||
               path.startsWith("/actuator/");
    }

    public static class Config {
        // Конфигурация фильтра (можно добавить параметры при необходимости)
    }
}
