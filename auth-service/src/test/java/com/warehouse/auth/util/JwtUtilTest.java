package com.warehouse.auth.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JwtUtilTest {

    private static final String SECRET =
            "MyVerySecretKeyForWarehouseManagementSystem2026";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);

    @Test
    void generatedToken_isValid_andCarriesUsernameAndRole() {
        String token = jwtUtil.generateToken("admin", "ADMIN");

        assertTrue(jwtUtil.isValid(token));
        assertEquals("admin", jwtUtil.extractUsername(token));
        assertEquals("ADMIN", jwtUtil.extractRole(token));
    }

    @Test
    void tamperedToken_isInvalid() {
        String token = jwtUtil.generateToken("admin", "ADMIN");
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertFalse(jwtUtil.isValid(tampered));
    }

    @Test
    void garbageToken_isInvalid() {
        assertFalse(jwtUtil.isValid("not-a-jwt"));
    }

    @Test
    void expiredToken_isInvalid() {
        JwtUtil shortLived = new JwtUtil(SECRET, -1_000);
        String token = shortLived.generateToken("admin", "ADMIN");

        assertFalse(jwtUtil.isValid(token));
        assertThrows(Exception.class, () -> jwtUtil.parseToken(token));
    }

    @Test
    void tokenSignedWithOtherSecret_isInvalid() {
        JwtUtil other = new JwtUtil(
                "AnotherCompletelyDifferentSecretKey1234567890", 60_000);

        assertFalse(jwtUtil.isValid(other.generateToken("admin", "ADMIN")));
    }
}
