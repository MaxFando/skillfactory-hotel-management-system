package com.skillfactory.hotel.hotels.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO для отображения информации об отеле
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelDto {

    private Long id;
    private String name;
    private String address;
    private String city;
    private BigDecimal rating;
    private LocalDateTime createdAt;
}
