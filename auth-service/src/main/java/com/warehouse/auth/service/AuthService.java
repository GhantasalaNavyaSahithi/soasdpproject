package com.warehouse.auth.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.warehouse.auth.dto.LoginResponse;
import com.warehouse.auth.dto.UserResponse;
import com.warehouse.auth.entity.User;
import com.warehouse.auth.exception.BadRequestException;
import com.warehouse.auth.exception.ConflictException;
import com.warehouse.auth.exception.UnauthorizedException;
import com.warehouse.auth.repository.UserRepository;
import com.warehouse.auth.util.JwtUtil;

@Service
public class AuthService {

    public static final String ROLE_USER = "USER";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /** Public self-registration. Always creates a USER (never an admin). */
    public UserResponse register(String username, String password) {
        if (username == null || username.isBlank()
                || username.trim().length() < 3) {
            throw new BadRequestException(
                    "Username must be at least 3 characters");
        }
        if (password == null || password.length() < 6) {
            throw new BadRequestException(
                    "Password must be at least 6 characters");
        }

        String cleanName = username.trim();

        if (userRepository.existsByUsername(cleanName)) {
            throw new ConflictException("Username already exists");
        }

        return toResponse(userRepository.save(new User(
                null, cleanName, passwordEncoder.encode(password),
                ROLE_USER)));
    }

    public LoginResponse login(String username, String password) {
        if (username == null || username.isBlank()
                || password == null || password.isEmpty()) {
            throw new BadRequestException(
                    "Username and password are required");
        }

        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new UnauthorizedException(
                        "Invalid username or password"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new UnauthorizedException("Invalid username or password");
        }

        String token = jwtUtil.generateToken(user.getUsername(),
                user.getRole());

        return new LoginResponse(token, user.getUsername(), user.getRole());
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    /** Creates a user with a given role if it does not exist (seed data). */
    public void seedUser(String username, String rawPassword, String role) {
        if (!userRepository.existsByUsername(username)) {
            userRepository.save(new User(null, username,
                    passwordEncoder.encode(rawPassword), role));
        }
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(),
                user.getRole());
    }
}
