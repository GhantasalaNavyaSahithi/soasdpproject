package com.warehouse.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.warehouse.auth.dto.LoginRequest;
import com.warehouse.auth.dto.LoginResponse;
import com.warehouse.auth.entity.User;
import com.warehouse.auth.service.AuthService;
import com.warehouse.auth.util.JwtUtil;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    public AuthController(AuthService authService,
                          JwtUtil jwtUtil) {

        this.authService = authService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<User> register(
            @RequestBody User user) {

        return ResponseEntity.ok(
                authService.register(user)
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request) {

        try {

            User user =
                    authService.findByUsername(
                            request.getUsername()
                    );

            boolean valid =
                    authService.checkPassword(
                            request.getPassword(),
                            user.getPassword()
                    );

            if (!valid) {

                return ResponseEntity
                        .status(401)
                        .body("Invalid username or password");
            }

            String token =
                    jwtUtil.generateToken(
                            user.getUsername(),
                            user.getRole()
                    );

            LoginResponse response =
                    new LoginResponse(
                            token,
                            user.getUsername(),
                            user.getRole()
                    );

            return ResponseEntity.ok(response);

        } catch (Exception e) {

            return ResponseEntity
                    .status(401)
                    .body("Invalid username or password");
        }
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {

        return ResponseEntity.ok(
                authService.getAllUsers()
        );
    }
}