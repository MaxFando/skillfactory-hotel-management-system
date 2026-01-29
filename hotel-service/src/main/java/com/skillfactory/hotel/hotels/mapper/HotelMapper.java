package com.skillfactory.hotel.hotels.mapper;

import com.skillfactory.hotel.hotels.dto.HotelDto;
import com.skillfactory.hotel.hotels.dto.HotelRequest;
import com.skillfactory.hotel.hotels.entity.Hotel;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * MapStruct mapper для Hotel
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface HotelMapper {

    HotelDto toDto(Hotel hotel);

    Hotel toEntity(HotelRequest request);

    void updateEntity(HotelRequest request, @MappingTarget Hotel hotel);
}
