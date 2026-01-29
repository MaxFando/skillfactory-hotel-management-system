package com.skillfactory.booking.repository;

import com.skillfactory.booking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Найти все бронирования пользователя
     */
    List<Booking> findByUserId(Long userId);

    /**
     * Найти все бронирования для номера
     */
    List<Booking> findByRoomId(Long roomId);

    /**
     * Найти бронирование по requestId (идемпотентность)
     */
    Optional<Booking> findByRequestId(String requestId);

    /**
     * Проверить существование бронирования по requestId
     */
    boolean existsByRequestId(String requestId);
}
