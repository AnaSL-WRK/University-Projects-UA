package ua.tqs.tocanet.sportequipmentrenting.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.LoginRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AuthResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.RegisterRequest;
import ua.tqs.tocanet.sportequipmentrenting.service.AuthService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse resp = authService.register(request);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse resp = authService.login(request);
        return ResponseEntity.ok(resp);
    }
}
