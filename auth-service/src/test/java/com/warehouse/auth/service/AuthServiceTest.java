package com.warehouse.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.warehouse.auth.dto.LoginResponse;
import com.warehouse.auth.dto.UserResponse;
import com.warehouse.auth.entity.User;
import com.warehouse.auth.exception.BadRequestException;
import com.warehouse.auth.exception.ConflictException;
import com.warehouse.auth.exception.UnauthorizedException;
import com.warehouse.auth.repository.UserRepository;
import com.warehouse.auth.util.JwtUtil;

class AuthServiceTest {

    private UserRepository repository;
    private PasswordEncoder encoder;
    private JwtUtil jwtUtil;
    private AuthService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        jwtUtil = new JwtUtil(
                "MyVerySecretKeyForWarehouseManagementSystem2026", 60_000);
        service = new AuthService(repository, encoder, jwtUtil);

        when(repository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(1L);
            return u;
        });
    }

    @Test
    void register_createsUserRole_andHashesPassword() {
        UserResponse response = service.register("newuser", "secret123");

        assertEquals("USER", response.getRole());
        assertEquals("newuser", response.getUsername());
    }

    @Test
    void register_storesHashedPassword() {
        service.register("newuser", "secret123");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());

        assertNotEquals("secret123", captor.getValue().getPassword());
        assertTrue(encoder.matches("secret123", captor.getValue().getPassword()));
    }

    @Test
    void register_duplicateUsername_throwsConflict() {
        when(repository.existsByUsername("taken")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.register("taken", "secret123"));
        verify(repository, never()).save(any());
    }

    @Test
    void register_shortPassword_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.register("newuser", "123"));
    }

    @Test
    void register_shortUsername_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.register("ab", "secret123"));
    }

    @Test
    void login_validCredentials_returnsTokenWithRole() {
        User user = new User(1L, "admin", encoder.encode("admin123"), "ADMIN");
        when(repository.findByUsername("admin")).thenReturn(Optional.of(user));

        LoginResponse response = service.login("admin", "admin123");

        assertEquals("admin", response.getUsername());
        assertEquals("ADMIN", response.getRole());
        assertTrue(jwtUtil.isValid(response.getToken()));
        assertEquals("ADMIN", jwtUtil.extractRole(response.getToken()));
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        User user = new User(1L, "admin", encoder.encode("admin123"), "ADMIN");
        when(repository.findByUsername("admin")).thenReturn(Optional.of(user));

        assertThrows(UnauthorizedException.class,
                () -> service.login("admin", "wrong"));
    }

    @Test
    void login_unknownUser_throwsUnauthorized() {
        when(repository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class,
                () -> service.login("ghost", "whatever"));
    }

    @Test
    void login_missingFields_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.login("", "x"));
        assertThrows(BadRequestException.class,
                () -> service.login("admin", null));
    }

    @Test
    void seedUser_skipsExistingUser() {
        when(repository.existsByUsername("admin")).thenReturn(true);

        service.seedUser("admin", "admin123", "ADMIN");

        verify(repository, never()).save(any());
    }

    @Test
    void seedUser_createsMissingUser() {
        when(repository.existsByUsername("admin")).thenReturn(false);

        service.seedUser("admin", "admin123", "ADMIN");

        verify(repository).save(any(User.class));
    }
}
