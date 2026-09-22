package com.warehouse.gateway.util;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    // =========================================
    // CREATE SECRET KEY
    // =========================================

    private SecretKey getKey() {

        return Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );
    }

    // =========================================
    // VALIDATE JWT TOKEN
    // =========================================

    public boolean validateToken(String token) {

        try {

            if (token == null || token.isBlank()) {
                return false;
            }

            Claims claims =
                    Jwts.parser()
                            .verifyWith(getKey())
                            .build()
                            .parseSignedClaims(token)
                            .getPayload();

            // Check username/subject
            if (claims.getSubject() == null
                    || claims.getSubject().isBlank()) {

                System.out.println(
                        "JWT VALIDATION ERROR: Missing subject"
                );

                return false;
            }

            // Check expiration
            Date expiration =
                    claims.getExpiration();

            if (expiration == null) {

                System.out.println(
                        "JWT VALIDATION ERROR: Missing expiration"
                );

                return false;
            }

            if (expiration.before(new Date())) {

                System.out.println(
                        "JWT VALIDATION ERROR: Token expired"
                );

                return false;
            }

            System.out.println(
                    "JWT VALIDATION SUCCESS: "
                            + claims.getSubject()
            );

            return true;

        } catch (Exception e) {

            System.out.println(
                    "JWT VALIDATION ERROR: "
                            + e.getMessage()
            );

            return false;
        }
    }
}