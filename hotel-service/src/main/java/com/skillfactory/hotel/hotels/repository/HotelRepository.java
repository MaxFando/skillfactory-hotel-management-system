package com.skillfactory.hotel.hotels.repository;

import com.skillfactory.hotel.hotels.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository для работы с отелями
 */
@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long> {

    List<Hotel> findByCity(String city);
    
    List<Hotel> findByNameContainingIgnoreCase(String name);
}
