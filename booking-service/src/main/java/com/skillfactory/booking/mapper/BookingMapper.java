package com.skillfactory.booking.mapper;

import com.skillfactory.booking.dto.BookingDto;
import com.skillfactory.booking.entity.Booking;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct маппер для Booking
 */
@Mapper(componentModel = "spring")
public interface BookingMapper {

    @Mapping(target = "status", expression = "java(booking.getStatus().name())")
    BookingDto toDto(Booking booking);
}
