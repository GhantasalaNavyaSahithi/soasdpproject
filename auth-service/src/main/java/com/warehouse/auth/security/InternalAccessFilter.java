package com.warehouse.auth.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Blocks direct calls to the service port. Only the API gateway and other
 * services know the X-Internal-Key value.
 */
@Component
public class InternalAccessFilter extends OncePerRequestFilter {

    private final boolean enabled;
    private final byte[] key;

    public InternalAccessFilter(
            @Value("${security.internal.enabled:false}") boolean enabled,
            @Value("${internal.api-key:warehouse-internal-key-change-me}") String key) {
        this.enabled = enabled;
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !enabled
                || "OPTIONS".equals(request.getMethod())
                || path.startsWith("/actuator")
                || path.equals("/error")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/register");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String given = request.getHeader("X-Internal-Key");
        if (given != null
                && MessageDigest.isEqual(key, given.getBytes(StandardCharsets.UTF_8))) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.getWriter().write("{\"timestamp\":\"" + Instant.now()
                + "\",\"status\":403,\"error\":\"Forbidden\","
                + "\"message\":\"Direct access is not allowed. Use the API gateway\"}");
    }
}
