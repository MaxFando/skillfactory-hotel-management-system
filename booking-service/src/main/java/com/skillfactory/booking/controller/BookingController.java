package com.skillfactory.booking.controller;

import com.skillfactory.booking.dto.BookingDto;
import com.skillfactory.booking.dto.BookingRequest;
import com.skillfactory.booking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller для управления бронированиями
 */
@Slf4j
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /**
     * Создать новое бронирование
     * 
     * Note: В production userId должен извлекаться из JWT токена
     * Здесь для простоты передаётся через header
     */
    @PostMapping
    public ResponseEntity<BookingDto> createBooking(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody BookingRequest request) {
        
        log.info("POST /api/bookings - user: {}, room: {}", userId, request.getRoomId());
        
        BookingDto booking = bookingService.createBooking(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    /**
     * Получить все бронирования пользователя
     */
    @GetMapping("/my")
    public ResponseEntity<List<BookingDto>> getMyBookings(
            @RequestHeader("X-User-Id") Long userId) {
        
        log.info("GET /api/bookings/my - user: {}", userId);
        
        List<BookingDto> bookings = bookingService.getUserBookings(userId);
        return ResponseEntity.ok(bookings);
    }

    /**
     * Получить бронирование по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<BookingDto> getBookingById(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        
        log.info("GET /api/bookings/{} - user: {}", id, userId);
        
        BookingDto booking = bookingService.getBookingById(id);
        
        // Проверка прав доступа
        if (!booking.getUserId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        return ResponseEntity.ok(booking);
    }

    /**
     * Отменить бронирование
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelBooking(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        
        log.info("DELETE /api/bookings/{} - user: {}", id, userId);
        
        bookingService.cancelBooking(id, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Получить все бронирования (ADMIN)
     */
    @GetMapping
    public ResponseEntity<List<BookingDto>> getAllBookings(
            @RequestHeader("X-User-Role") String role) {
        
        log.info("GET /api/bookings - role: {}", role);
        
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        List<BookingDto> bookings = bookingService.getAllBookings();
        return ResponseEntity.ok(bookings);
    }
}
