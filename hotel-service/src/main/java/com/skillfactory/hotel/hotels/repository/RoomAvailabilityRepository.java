package com.skillfactory.hotel.hotels.repository;

import com.skillfactory.hotel.hotels.entity.RoomAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository для работы с занятостью номеров
 */
@Repository
public interface RoomAvailabilityRepository extends JpaRepository<RoomAvailability, Long> {

    Optional<RoomAvailability> findByRequestId(String requestId);

    List<RoomAvailability> findByRoomId(Long roomId);

    /**
     * Проверка пересечения дат для номера
     */
    @Query("""
        SELECT CASE WHEN COUNT(ra) > 0 THEN true ELSE false END
        FROM RoomAvailability ra
        WHERE ra.roomId = :roomId
        AND ra.status = 'CONFIRMED'
        AND ra.startDate < :endDate
        AND ra.endDate > :startDate
        """)
    boolean existsOverlappingBooking(
            @Param("roomId") Long roomId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    void deleteByRequestId(String requestId);
}
