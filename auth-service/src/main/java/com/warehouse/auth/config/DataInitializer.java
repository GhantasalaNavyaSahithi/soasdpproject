package com.warehouse.auth.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.warehouse.auth.service.AuthService;

/** Seeds demo accounts on first start so the app can be logged into. */
@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner seedUsers(AuthService authService) {
        return args -> {
            authService.seedUser("admin", "admin123", "ADMIN");
            authService.seedUser("manager", "manager123", "MANAGER");
            authService.seedUser("user", "user123", "USER");
        };
    }
}
