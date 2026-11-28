package com.warehouse.gateway.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/** Logged-out tokens, kept in memory until they would have expired anyway. */
@Component
public class TokenBlacklist {

    private final Map<String, Long> revoked = new ConcurrentHashMap<>();

    public void revoke(String token, long expiresAtMillis) {
        revoked.values().removeIf(expiry -> expiry < System.currentTimeMillis());
        revoked.put(token, expiresAtMillis);
    }

    public boolean isRevoked(String token) {
        return revoked.containsKey(token);
    }
}
