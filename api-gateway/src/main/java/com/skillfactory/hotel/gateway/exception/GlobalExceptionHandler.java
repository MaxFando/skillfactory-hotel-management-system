package com.skillfactory.hotel.gateway.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.DefaultErrorAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Глобальный обработчик исключений для API Gateway.
 */
@Slf4j
@Component
public class GlobalExceptionHandler extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        Map<String, Object> errorAttributes = super.getErrorAttributes(request, options);
        
        Throwable error = getError(request);
        
        if (error instanceof ResponseStatusException responseStatusException) {
            errorAttributes.put("status", responseStatusException.getStatusCode().value());
            errorAttributes.put("error", responseStatusException.getReason());
        } else {
            errorAttributes.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            errorAttributes.put("error", "Internal Server Error");
        }
        
        log.error("Gateway error: {}", errorAttributes);
        
        return errorAttributes;
    }
}
