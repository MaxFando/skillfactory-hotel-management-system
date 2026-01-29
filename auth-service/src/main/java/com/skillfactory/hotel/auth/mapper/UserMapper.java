package com.skillfactory.hotel.auth.mapper;

import com.skillfactory.hotel.auth.dto.AuthResponse;
import com.skillfactory.hotel.auth.dto.UserDto;
import com.skillfactory.hotel.auth.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper для конвертации User entity в DTO
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "role", expression = "java(user.getRole().name())")
    UserDto toDto(User user);

    @Mapping(target = "role", expression = "java(user.getRole().name())")
    @Mapping(target = "token", source = "token")
    AuthResponse toAuthResponse(User user, String token);
}
