package com.skillfactory.hotel.hotels.mapper;

import com.skillfactory.hotel.hotels.dto.RoomDto;
import com.skillfactory.hotel.hotels.dto.RoomRequest;
import com.skillfactory.hotel.hotels.entity.Room;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * MapStruct mapper для Room
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface RoomMapper {

    @Mapping(target = "roomType", expression = "java(room.getRoomType().name())")
    RoomDto toDto(Room room);

    @Mapping(target = "roomType", expression = "java(Room.RoomType.valueOf(request.getRoomType()))")
    @Mapping(target = "timesBooked", constant = "0")
    @Mapping(target = "version", constant = "0L")
    Room toEntity(RoomRequest request);

    @Mapping(target = "roomType", expression = "java(request.getRoomType() != null ? Room.RoomType.valueOf(request.getRoomType()) : room.getRoomType())")
    void updateEntity(RoomRequest request, @MappingTarget Room room);
}
