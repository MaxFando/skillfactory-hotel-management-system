package com.skillfactory.hotel.auth.controller;

import com.skillfactory.hotel.auth.dto.UpdateUserRequest;
import com.skillfactory.hotel.auth.dto.UserDto;
import com.skillfactory.hotel.auth.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller для управления пользователями (ADMIN)
 */
@Slf4j
@RestController
@RequestMapping("/auth/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * Получить всех пользователей (ADMIN)
     */
    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers() {
        log.info("GET /auth/users");
        List<UserDto> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    /**
     * Получить пользователя по ID (ADMIN)
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        log.info("GET /auth/users/{}", id);
        UserDto user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }

    /**
     * Обновить пользователя (ADMIN)
     */
    @PutMapping("/{id}")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        log.info("PUT /auth/users/{}", id);
        UserDto user = userService.updateUser(id, request);
        return ResponseEntity.ok(user);
    }

    /**
     * Удалить пользователя (ADMIN)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        log.info("DELETE /auth/users/{}", id);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
