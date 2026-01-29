package com.skillfactory.hotel.hotels.controller;

import com.skillfactory.hotel.hotels.dto.*;
import com.skillfactory.hotel.hotels.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * REST Controller для управления номерами
 */
@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    /**
     * Получить список доступных номеров с фильтрами
     */
    @GetMapping
    public ResponseEntity<List<RoomDto>> getAvailableRooms(
            @RequestParam(required = false) Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String roomType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        
        log.info("GET /api/rooms - hotelId: {}, dates: {} to {}", hotelId, startDate, endDate);
        
        List<RoomDto> rooms = roomService.findAvailableRooms(
                hotelId, startDate, endDate, roomType, minPrice, maxPrice);
        
        return ResponseEntity.ok(rooms);
    }

    /**
     * Получить рекомендованные номера (сортировка по times_booked)
     */
    @GetMapping("/recommend")
    public ResponseEntity<List<RoomDto>> getRecommendedRooms(
            @RequestParam Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        log.info("GET /api/rooms/recommend - hotelId: {}, dates: {} to {}", hotelId, startDate, endDate);
        
        List<RoomDto> rooms = roomService.getRecommendedRooms(hotelId, startDate, endDate);
        return ResponseEntity.ok(rooms);
    }

    /**
     * Получить номер по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<RoomDto> getRoomById(@PathVariable Long id) {
        log.info("GET /api/rooms/{}", id);
        RoomDto room = roomService.getRoomById(id);
        return ResponseEntity.ok(room);
    }

    /**
     * Создать новый номер (ADMIN)
     */
    @PostMapping
    public ResponseEntity<RoomDto> createRoom(@Valid @RequestBody RoomRequest request) {
        log.info("POST /api/rooms - hotelId: {}, roomNumber: {}", 
                request.getHotelId(), request.getRoomNumber());
        RoomDto room = roomService.createRoom(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(room);
    }

    /**
     * Обновить номер (ADMIN)
     */
    @PutMapping("/{id}")
    public ResponseEntity<RoomDto> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody RoomRequest request) {
        log.info("PUT /api/rooms/{}", id);
        RoomDto room = roomService.updateRoom(id, request);
        return ResponseEntity.ok(room);
    }

    /**
     * Удалить номер (ADMIN)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        log.info("DELETE /api/rooms/{}", id);
        roomService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Подтвердить доступность номера (INTERNAL - для Booking Service)
     */
    @PostMapping("/{id}/confirm-availability")
    public ResponseEntity<AvailabilityResponse> confirmAvailability(
            @PathVariable Long id,
            @Valid @RequestBody AvailabilityRequest request) {
        
        log.info("POST /api/rooms/{}/confirm-availability - requestId: {}", id, request.getRequestId());
        
        AvailabilityResponse response = roomService.confirmAvailability(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Снять блокировку номера (INTERNAL - компенсация)
     */
    @PostMapping("/{id}/release")
    public ResponseEntity<Void> releaseRoom(
            @PathVariable Long id,
            @RequestParam String requestId) {
        
        log.info("POST /api/rooms/{}/release - requestId: {}", id, requestId);
        
        roomService.releaseRoom(id, requestId);
        return ResponseEntity.ok().build();
    }

    /**
     * Получить статистику загруженности номеров (ADMIN)
     */
    @GetMapping("/statistics")
    public ResponseEntity<List<RoomDto>> getRoomStatistics() {
        log.info("GET /api/rooms/statistics");
        List<RoomDto> statistics = roomService.getRoomStatistics();
        return ResponseEntity.ok(statistics);
    }
}
