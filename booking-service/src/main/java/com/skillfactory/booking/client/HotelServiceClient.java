package com.skillfactory.booking.client;

import com.skillfactory.booking.dto.AvailabilityRequest;
import com.skillfactory.booking.dto.AvailabilityResponse;
import com.skillfactory.booking.dto.RoomDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * Feign Client для взаимодействия с Hotel Service
 */
@FeignClient(
        name = "hotel-service",
        path = "/api/rooms"
)
public interface HotelServiceClient {

    /**
     * Получить информацию о номере
     */
    @GetMapping("/{roomId}")
    RoomDto getRoomById(@PathVariable("roomId") Long roomId);

    /**
     * Подтвердить доступность номера (Saga Step 2)
     */
    @PostMapping("/{roomId}/confirm-availability")
    AvailabilityResponse confirmAvailability(
            @PathVariable("roomId") Long roomId,
            @RequestBody AvailabilityRequest request
    );

    /**
     * Снять блокировку номера (компенсация)
     */
    @PostMapping("/{roomId}/release")
    void releaseRoom(
            @PathVariable("roomId") Long roomId,
            @RequestParam("requestId") String requestId
    );
}
