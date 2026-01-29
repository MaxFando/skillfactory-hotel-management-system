package com.skillfactory.hotel.hotels.repository;

import com.skillfactory.hotel.hotels.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Repository для работы с номерами
 */
@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByHotelId(Long hotelId);

    List<Room> findByHotelIdAndAvailableTrue(Long hotelId);

    /**
     * Поиск доступных номеров с учётом занятости по датам
     */
    @Query("""
        SELECT r FROM Room r
        WHERE r.hotelId = :hotelId
        AND r.available = true
        AND (:roomType IS NULL OR r.roomType = :roomType)
        AND (:minPrice IS NULL OR r.pricePerNight >= :minPrice)
        AND (:maxPrice IS NULL OR r.pricePerNight <= :maxPrice)
        AND r.id NOT IN (
            SELECT ra.roomId FROM RoomAvailability ra
            WHERE ra.status = 'CONFIRMED'
            AND ra.startDate < :endDate
            AND ra.endDate > :startDate
        )
        """)
    List<Room> findAvailableRooms(
            @Param("hotelId") Long hotelId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("roomType") Room.RoomType roomType,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice
    );

    /**
     * Рекомендованные номера (сортировка по times_booked)
     */
    @Query("""
        SELECT r FROM Room r
        WHERE r.hotelId = :hotelId
        AND r.available = true
        AND r.id NOT IN (
            SELECT ra.roomId FROM RoomAvailability ra
            WHERE ra.status = 'CONFIRMED'
            AND ra.startDate < :endDate
            AND ra.endDate > :startDate
        )
        ORDER BY r.timesBooked ASC, r.id ASC
        """)
    List<Room> findRecommendedRooms(
            @Param("hotelId") Long hotelId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
