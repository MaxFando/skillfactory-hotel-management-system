package com.skillfactory.booking.service;

import com.skillfactory.booking.client.HotelServiceClient;
import com.skillfactory.booking.dto.*;
import com.skillfactory.booking.entity.Booking;
import com.skillfactory.booking.exception.InvalidBookingException;
import com.skillfactory.booking.exception.ResourceNotFoundException;
import com.skillfactory.booking.exception.RoomNotAvailableException;
import com.skillfactory.booking.mapper.BookingMapper;
import com.skillfactory.booking.repository.BookingRepository;
import feign.FeignException;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Сервис бронирования с поддержкой Saga паттерна
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final HotelServiceClient hotelServiceClient;
    private final BookingMapper bookingMapper;

    /**
     * Создать бронирование (Saga orchestration)
     */
    @Transactional
    @Retry(name = "hotelService", fallbackMethod = "createBookingFallback")
    public BookingDto createBooking(Long userId, BookingRequest request) {
        log.info("Creating booking for user {} - room {} from {} to {}", 
                userId, request.getRoomId(), request.getStartDate(), request.getEndDate());

        // Валидация
        validateBookingRequest(request);

        // Генерация requestId для идемпотентности
        String requestId = request.getRequestId() != null 
                ? request.getRequestId() 
                : UUID.randomUUID().toString();

        // Проверка идемпотентности
        if (bookingRepository.existsByRequestId(requestId)) {
            log.info("Booking already exists with requestId: {}", requestId);
            return bookingMapper.toDto(
                    bookingRepository.findByRequestId(requestId)
                            .orElseThrow(() -> new ResourceNotFoundException("Booking not found"))
            );
        }

        // Saga Step 1: Получить информацию о номере
        RoomDto room = getRoomInfo(request.getRoomId());
        
        if (!room.getAvailable()) {
            throw new RoomNotAvailableException("Room is not available (maintenance or out of service)");
        }

        // Рассчитать стоимость
        long nights = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate());
        BigDecimal totalPrice = room.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        // Создать запись в локальной БД со статусом PENDING
        Booking booking = Booking.builder()
                .userId(userId)
                .roomId(request.getRoomId())
                .hotelId(request.getHotelId())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalPrice(totalPrice)
                .status(Booking.BookingStatus.PENDING)
                .requestId(requestId)
                .build();

        booking = bookingRepository.save(booking);
        log.info("Booking created with PENDING status: {}", booking.getId());

        // Saga Step 2: Подтвердить доступность в Hotel Service
        try {
            AvailabilityRequest availabilityRequest = AvailabilityRequest.builder()
                    .startDate(request.getStartDate())
                    .endDate(request.getEndDate())
                    .bookingId(booking.getId())
                    .requestId(requestId)
                    .build();

            AvailabilityResponse response = hotelServiceClient.confirmAvailability(
                    request.getRoomId(), availabilityRequest);

            if (Boolean.TRUE.equals(response.getAvailable())) {
                booking.setStatus(Booking.BookingStatus.CONFIRMED);
                booking = bookingRepository.save(booking);
                log.info("Booking confirmed: {}", booking.getId());
            } else {
                throw new RoomNotAvailableException("Room confirmation failed: " + response.getMessage());
            }

        } catch (FeignException e) {
            log.error("Failed to confirm booking with hotel service: {}", e.getMessage());
            
            // Компенсация: обновить статус на FAILED
            booking.setStatus(Booking.BookingStatus.FAILED);
            booking.setFailureReason("Hotel service error: " + e.getMessage());
            bookingRepository.save(booking);
            
            throw new RoomNotAvailableException("Failed to confirm room availability: " + e.getMessage());
        }

        return bookingMapper.toDto(booking);
    }

    /**
     * Fallback метод при недоступности Hotel Service
     */
    @SuppressWarnings("unused")
    private BookingDto createBookingFallback(Long userId, BookingRequest request, Exception e) {
        log.error("Hotel service unavailable, fallback triggered: {}", e.getMessage());
        throw new RoomNotAvailableException("Hotel service is temporarily unavailable. Please try again later.");
    }

    /**
     * Получить информацию о номере из Hotel Service
     */
    @Retry(name = "hotelService")
    private RoomDto getRoomInfo(Long roomId) {
        try {
            return hotelServiceClient.getRoomById(roomId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        } catch (FeignException e) {
            log.error("Error fetching room info: {}", e.getMessage());
            throw new RoomNotAvailableException("Unable to fetch room information");
        }
    }

    /**
     * Получить все бронирования пользователя
     */
    public List<BookingDto> getUserBookings(Long userId) {
        log.info("Fetching bookings for user: {}", userId);
        return bookingRepository.findByUserId(userId).stream()
                .map(bookingMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить бронирование по ID
     */
    public BookingDto getBookingById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
        return bookingMapper.toDto(booking);
    }

    /**
     * Отменить бронирование (с компенсацией в Hotel Service)
     */
    @Transactional
    public void cancelBooking(Long id, Long userId) {
        log.info("Cancelling booking {} for user {}", id, userId);

        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        // Проверка прав доступа
        if (!booking.getUserId().equals(userId)) {
            throw new InvalidBookingException("You are not authorized to cancel this booking");
        }

        // Проверка статуса
        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new InvalidBookingException("Booking is already cancelled");
        }

        if (booking.getStatus() == Booking.BookingStatus.FAILED) {
            throw new InvalidBookingException("Cannot cancel a failed booking");
        }

        // Компенсация: снять блокировку в Hotel Service
        if (booking.getStatus() == Booking.BookingStatus.CONFIRMED) {
            try {
                hotelServiceClient.releaseRoom(booking.getRoomId(), booking.getRequestId());
                log.info("Room released successfully: {}", booking.getRoomId());
            } catch (FeignException e) {
                log.error("Failed to release room in hotel service: {}", e.getMessage());
                // Продолжаем отмену даже если не удалось освободить номер
                // (администратор может разобраться вручную)
            }
        }

        // Обновить статус
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        
        log.info("Booking cancelled successfully: {}", id);
    }

    /**
     * Валидация запроса на бронирование
     */
    private void validateBookingRequest(BookingRequest request) {
        if (request.getStartDate().isBefore(LocalDate.now())) {
            throw new InvalidBookingException("Start date cannot be in the past");
        }

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new InvalidBookingException("End date must be after start date");
        }

        if (request.getEndDate().equals(request.getStartDate())) {
            throw new InvalidBookingException("Booking must be at least one night");
        }

        long nights = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate());
        if (nights > 30) {
            throw new InvalidBookingException("Maximum booking duration is 30 nights");
        }
    }

    /**
     * Получить все бронирования (ADMIN)
     */
    public List<BookingDto> getAllBookings() {
        return bookingRepository.findAll().stream()
                .map(bookingMapper::toDto)
                .collect(Collectors.toList());
    }
}
