package com.skillfactory.hotel.hotels.controller;

import com.skillfactory.hotel.hotels.dto.HotelDto;
import com.skillfactory.hotel.hotels.dto.HotelRequest;
import com.skillfactory.hotel.hotels.service.HotelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller для управления отелями
 */
@Slf4j
@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
public class HotelController {

    private final HotelService hotelService;

    /**
     * Получить все отели
     */
    @GetMapping
    public ResponseEntity<List<HotelDto>> getAllHotels(
            @RequestParam(required = false) String city) {
        log.info("GET /api/hotels - city: {}", city);
        
        List<HotelDto> hotels = city != null 
                ? hotelService.getHotelsByCity(city)
                : hotelService.getAllHotels();
        
        return ResponseEntity.ok(hotels);
    }

    /**
     * Получить отель по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<HotelDto> getHotelById(@PathVariable Long id) {
        log.info("GET /api/hotels/{}", id);
        HotelDto hotel = hotelService.getHotelById(id);
        return ResponseEntity.ok(hotel);
    }

    /**
     * Создать новый отель (ADMIN)
     */
    @PostMapping
    public ResponseEntity<HotelDto> createHotel(@Valid @RequestBody HotelRequest request) {
        log.info("POST /api/hotels - name: {}", request.getName());
        HotelDto hotel = hotelService.createHotel(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(hotel);
    }

    /**
     * Обновить отель (ADMIN)
     */
    @PutMapping("/{id}")
    public ResponseEntity<HotelDto> updateHotel(
            @PathVariable Long id,
            @Valid @RequestBody HotelRequest request) {
        log.info("PUT /api/hotels/{}", id);
        HotelDto hotel = hotelService.updateHotel(id, request);
        return ResponseEntity.ok(hotel);
    }

    /**
     * Удалить отель (ADMIN)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteHotel(@PathVariable Long id) {
        log.info("DELETE /api/hotels/{}", id);
        hotelService.deleteHotel(id);
        return ResponseEntity.noContent().build();
    }
}
