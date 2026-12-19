package com.autoheal.robo.controller;

import com.autoheal.robo.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtService jwtService;
    private final String adminUser;
    private final String adminPassword;

    public AuthController(
            JwtService jwtService,
            @Value("${app.auth.username:admin}") String adminUser,
            @Value("${app.auth.password:admin123}") String adminPassword) {
        this.jwtService = jwtService;
        this.adminUser = adminUser;
        this.adminPassword = adminPassword;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        if (!adminUser.equals(request.username()) || !adminPassword.equals(request.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciais inválidas."));
        }
        String token = jwtService.generateToken(request.username());
        return ResponseEntity.ok(Map.of(
                "token", token,
                "username", request.username()
        ));
    }
}
