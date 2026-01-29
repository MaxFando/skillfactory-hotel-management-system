package com.skillfactory.hotel.gateway.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit тесты для JwtUtil
 */
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private SecretKey secretKey;
    private final String testSecret = "your-super-secret-jwt-key-change-this-in-production-min-256-bits";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(testSecret);
        secretKey = Keys.hmacShaKeyFor(testSecret.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void validateToken_ValidToken_ReturnsTrue() {
        String token = createTestToken("testuser", "1", "USER");
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    void validateToken_InvalidToken_ReturnsFalse() {
        String invalidToken = "invalid.token.here";
        assertFalse(jwtUtil.validateToken(invalidToken));
    }

    @Test
    void extractUsername_ValidToken_ReturnsUsername() {
        String username = "testuser";
        String token = createTestToken(username, "1", "USER");
        
        assertEquals(username, jwtUtil.extractUsername(token));
    }

    @Test
    void extractUserId_ValidToken_ReturnsUserId() {
        String userId = "123";
        String token = createTestToken("testuser", userId, "USER");
        
        assertEquals(userId, jwtUtil.extractUserId(token));
    }

    @Test
    void extractRole_ValidToken_ReturnsRole() {
        String role = "ADMIN";
        String token = createTestToken("testuser", "1", role);
        
        assertEquals(role, jwtUtil.extractRole(token));
    }

    @Test
    void isTokenExpired_ExpiredToken_ReturnsTrue() {
        String expiredToken = createExpiredToken();
        assertTrue(jwtUtil.isTokenExpired(expiredToken));
    }

    // Helper methods

    private String createTestToken(String username, String userId, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000)) // 1 hour
                .signWith(secretKey)
                .compact();
    }

    private String createExpiredToken() {
        return Jwts.builder()
                .subject("testuser")
                .claim("userId", "1")
                .claim("role", "USER")
                .issuedAt(new Date(System.currentTimeMillis() - 7200000)) // 2 hours ago
                .expiration(new Date(System.currentTimeMillis() - 3600000)) // 1 hour ago
                .signWith(secretKey)
                .compact();
    }
}
