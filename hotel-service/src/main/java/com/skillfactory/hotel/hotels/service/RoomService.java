package com.skillfactory.hotel.hotels.service;

import com.skillfactory.hotel.hotels.dto.*;
import com.skillfactory.hotel.hotels.entity.Room;
import com.skillfactory.hotel.hotels.entity.RoomAvailability;
import com.skillfactory.hotel.hotels.exception.ResourceNotFoundException;
import com.skillfactory.hotel.hotels.exception.RoomNotAvailableException;
import com.skillfactory.hotel.hotels.mapper.RoomMapper;
import com.skillfactory.hotel.hotels.repository.RoomAvailabilityRepository;
import com.skillfactory.hotel.hotels.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Сервис для управления номерами
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomAvailabilityRepository availabilityRepository;
    private final RoomMapper roomMapper;

    /**
     * Получить все номера отеля
     */
    public List<RoomDto> getRoomsByHotelId(Long hotelId) {
        return roomRepository.findByHotelId(hotelId).stream()
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить номер по ID
     */
    public RoomDto getRoomById(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
        return roomMapper.toDto(room);
    }

    /**
     * Создать новый номер
     */
    @Transactional
    public RoomDto createRoom(RoomRequest request) {
        log.info("Creating new room: {} in hotel {}", request.getRoomNumber(), request.getHotelId());
        
        Room room = roomMapper.toEntity(request);
        room = roomRepository.save(room);
        
        log.info("Room created successfully: {}", room.getId());
        return roomMapper.toDto(room);
    }

    /**
     * Обновить номер
     */
    @Transactional
    public RoomDto updateRoom(Long id, RoomRequest request) {
        log.info("Updating room: {}", id);
        
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
        
        roomMapper.updateEntity(request, room);
        room = roomRepository.save(room);
        
        log.info("Room updated successfully: {}", id);
        return roomMapper.toDto(room);
    }

    /**
     * Удалить номер
     */
    @Transactional
    public void deleteRoom(Long id) {
        log.info("Deleting room: {}", id);
        
        if (!roomRepository.existsById(id)) {
            throw new ResourceNotFoundException("Room not found with id: " + id);
        }
        
        roomRepository.deleteById(id);
        log.info("Room deleted successfully: {}", id);
    }

    /**
     * Поиск доступных номеров с фильтрами
     */
    public List<RoomDto> findAvailableRooms(
            Long hotelId,
            LocalDate startDate,
            LocalDate endDate,
            String roomType,
            BigDecimal minPrice,
            BigDecimal maxPrice) {
        
        Room.RoomType type = roomType != null ? Room.RoomType.valueOf(roomType) : null;
        
        return roomRepository.findAvailableRooms(hotelId, startDate, endDate, type, minPrice, maxPrice)
                .stream()
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить рекомендованные номера (алгоритм планирования занятости)
     */
    public List<RoomDto> getRecommendedRooms(Long hotelId, LocalDate startDate, LocalDate endDate) {
        log.info("Getting recommended rooms for hotel {} from {} to {}", hotelId, startDate, endDate);
        
        return roomRepository.findRecommendedRooms(hotelId, startDate, endDate)
                .stream()
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Подтвердить доступность номера (Saga Step 2)
     */
    @Transactional
    public AvailabilityResponse confirmAvailability(Long roomId, AvailabilityRequest request) {
        log.info("Confirming availability for room {} with requestId: {}", roomId, request.getRequestId());
        
        // Проверка идемпотентности
        if (availabilityRepository.findByRequestId(request.getRequestId()).isPresent()) {
            log.info("Request already processed: {}", request.getRequestId());
            return AvailabilityResponse.builder()
                    .available(true)
                    .message("Room availability already confirmed")
                    .requestId(request.getRequestId())
                    .build();
        }
        
        // Проверка существования номера
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + roomId));
        
        // Проверка операционной доступности
        if (!room.getAvailable()) {
            throw new RoomNotAvailableException("Room is not available (maintenance or out of service)");
        }
        
        // Проверка пересечения дат
        if (availabilityRepository.existsOverlappingBooking(roomId, request.getStartDate(), request.getEndDate())) {
            throw new RoomNotAvailableException("Room is already booked for the selected dates");
        }
        
        // Создание записи о занятости
        RoomAvailability availability = RoomAvailability.builder()
                .roomId(roomId)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .bookingId(request.getBookingId())
                .requestId(request.getRequestId())
                .status(RoomAvailability.Status.CONFIRMED)
                .build();
        
        availabilityRepository.save(availability);
        
        // Увеличить счётчик times_booked
        room.setTimesBooked(room.getTimesBooked() + 1);
        roomRepository.save(room);
        
        log.info("Room availability confirmed. TimesBooked: {}", room.getTimesBooked());
        
        return AvailabilityResponse.builder()
                .available(true)
                .message("Room availability confirmed")
                .requestId(request.getRequestId())
                .build();
    }

    /**
     * Снять блокировку номера (компенсация Saga)
     */
    @Transactional
    public void releaseRoom(Long roomId, String requestId) {
        log.info("Releasing room {} with requestId: {}", roomId, requestId);
        
        availabilityRepository.findByRequestId(requestId).ifPresent(availability -> {
            availabilityRepository.delete(availability);
            
            // Уменьшить счётчик times_booked
            roomRepository.findById(roomId).ifPresent(room -> {
                if (room.getTimesBooked() > 0) {
                    room.setTimesBooked(room.getTimesBooked() - 1);
                    roomRepository.save(room);
                }
            });
            
            log.info("Room released successfully");
        });
    }

    /**
     * Получить статистику загруженности номеров (ADMIN)
     */
    public List<RoomDto> getRoomStatistics() {
        return roomRepository.findAll().stream()
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }
}
