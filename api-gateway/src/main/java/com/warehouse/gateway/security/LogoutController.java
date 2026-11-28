package com.warehouse.gateway.security;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.warehouse.gateway.util.JwtUtil;

@RestController
public class LogoutController {

    private final JwtUtil jwtUtil;
    private final TokenBlacklist blacklist;

    public LogoutController(JwtUtil jwtUtil, TokenBlacklist blacklist) {
        this.jwtUtil = jwtUtil;
        this.blacklist = blacklist;
    }

    @PostMapping("/gateway/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = "Authorization", required = false) String header) {

        if (header == null || !header.startsWith("Bearer ")) {
            return unauthorized();
        }
        String token = header.substring(7).trim();
        return jwtUtil.parseToken(token)
                .map(claims -> {
                    long expiry = claims.getExpiration() == null
                            ? Long.MAX_VALUE : claims.getExpiration().getTime();
                    blacklist.revoke(token, expiry);
                    return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
                })
                .orElseGet(this::unauthorized);
    }

    private ResponseEntity<Map<String, String>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Invalid or missing token"));
    }
}
