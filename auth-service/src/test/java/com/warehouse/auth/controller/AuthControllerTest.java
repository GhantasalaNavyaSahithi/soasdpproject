package com.warehouse.auth.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.auth.dto.LoginResponse;
import com.warehouse.auth.dto.UserResponse;
import com.warehouse.auth.exception.BadRequestException;
import com.warehouse.auth.exception.ConflictException;
import com.warehouse.auth.exception.GlobalExceptionHandler;
import com.warehouse.auth.exception.UnauthorizedException;
import com.warehouse.auth.service.AuthService;

class AuthControllerTest {

    private AuthService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(AuthService.class);
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void login_success_returnsTokenUsernameAndRole() throws Exception {
        when(service.login("admin", "admin123"))
                .thenReturn(new LoginResponse("tok", "admin", "ADMIN"));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void login_badCredentials_returns401() throws Exception {
        when(service.login("admin", "bad"))
                .thenThrow(new UnauthorizedException("Invalid username or password"));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"bad\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid username or password"));
    }

    @Test
    void login_malformedBody_returns400() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("nope"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_returns201() throws Exception {
        when(service.register("newuser", "secret123"))
                .thenReturn(new UserResponse(1L, "newuser", "USER"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newuser\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void register_ignoresRoleSuppliedByClient() throws Exception {
        when(service.register("newuser", "secret123"))
                .thenReturn(new UserResponse(1L, "newuser", "USER"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newuser\",\"password\":\"secret123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void register_duplicate_returns409() throws Exception {
        when(service.register("taken", "secret123"))
                .thenThrow(new ConflictException("Username already exists"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"taken\",\"password\":\"secret123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void register_weakPassword_returns400() throws Exception {
        when(service.register("newuser", "1"))
                .thenThrow(new BadRequestException("Password must be at least 6 characters"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newuser\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void users_neverExposePasswordHashes() throws Exception {
        when(service.getAllUsers())
                .thenReturn(List.of(new UserResponse(1L, "admin", "ADMIN")));

        mvc.perform(get("/api/auth/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("admin"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }
}
