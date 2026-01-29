package com.skillfactory.hotel.hotels.service;

import com.skillfactory.hotel.hotels.dto.HotelDto;
import com.skillfactory.hotel.hotels.dto.HotelRequest;
import com.skillfactory.hotel.hotels.entity.Hotel;
import com.skillfactory.hotel.hotels.exception.ResourceNotFoundException;
import com.skillfactory.hotel.hotels.mapper.HotelMapper;
import com.skillfactory.hotel.hotels.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Сервис для управления отелями
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HotelService {

    private final HotelRepository hotelRepository;
    private final HotelMapper hotelMapper;

    /**
     * Получить все отели
     */
    public List<HotelDto> getAllHotels() {
        return hotelRepository.findAll().stream()
                .map(hotelMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить отель по ID
     */
    public HotelDto getHotelById(Long id) {
        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + id));
        return hotelMapper.toDto(hotel);
    }

    /**
     * Создать новый отель
     */
    @Transactional
    public HotelDto createHotel(HotelRequest request) {
        log.info("Creating new hotel: {}", request.getName());
        
        Hotel hotel = hotelMapper.toEntity(request);
        hotel = hotelRepository.save(hotel);
        
        log.info("Hotel created successfully: {}", hotel.getId());
        return hotelMapper.toDto(hotel);
    }

    /**
     * Обновить отель
     */
    @Transactional
    public HotelDto updateHotel(Long id, HotelRequest request) {
        log.info("Updating hotel: {}", id);
        
        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + id));
        
        hotelMapper.updateEntity(request, hotel);
        hotel = hotelRepository.save(hotel);
        
        log.info("Hotel updated successfully: {}", id);
        return hotelMapper.toDto(hotel);
    }

    /**
     * Удалить отель
     */
    @Transactional
    public void deleteHotel(Long id) {
        log.info("Deleting hotel: {}", id);
        
        if (!hotelRepository.existsById(id)) {
            throw new ResourceNotFoundException("Hotel not found with id: " + id);
        }
        
        hotelRepository.deleteById(id);
        log.info("Hotel deleted successfully: {}", id);
    }

    /**
     * Получить отели по городу
     */
    public List<HotelDto> getHotelsByCity(String city) {
        return hotelRepository.findByCity(city).stream()
                .map(hotelMapper::toDto)
                .collect(Collectors.toList());
    }
}
