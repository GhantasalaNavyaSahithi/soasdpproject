package com.warehouse.gateway.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class JwtUtilTest {

    static final String SECRET =
            "MyVerySecretKeyForWarehouseManagementSystem2026";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET);

    static String token(String secret, String user, String role, long ttlMs) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(user)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttlMs))
                .signWith(key)
                .compact();
    }

    @Test
    void validToken_isAccepted() {
        String t = token(SECRET, "admin", "ADMIN", 60_000);

        assertTrue(jwtUtil.validateToken(t));
        assertEquals("admin", jwtUtil.parseToken(t).get().getSubject());
        assertEquals("ADMIN", jwtUtil.parseToken(t).get().get("role", String.class));
    }

    @Test
    void expiredToken_isRejected() {
        assertFalse(jwtUtil.validateToken(token(SECRET, "admin", "ADMIN", -5_000)));
    }

    @Test
    void wrongSignature_isRejected() {
        String t = token("AnotherCompletelyDifferentSecretKey1234567890",
                "admin", "ADMIN", 60_000);
        assertFalse(jwtUtil.validateToken(t));
    }

    @Test
    void garbage_isRejected() {
        assertFalse(jwtUtil.validateToken("abc.def.ghi"));
        assertTrue(jwtUtil.parseToken("").isEmpty());
    }
}
