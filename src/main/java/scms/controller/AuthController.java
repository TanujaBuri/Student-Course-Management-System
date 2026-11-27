package scms.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import scms.dto.AuthResponseDTO;
import scms.dto.LoginRequestDTO;
import scms.entity.User;
import scms.service.AuthService;
import scms.service.JwtService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(
            AuthService authService,
            JwtService jwtService) {

        this.authService = authService;
        this.jwtService = jwtService;
    }

    // POST /api/auth/login — Verify credentials and return JWT + user info
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO request) {

        User user = authService.login(request);
        String token = jwtService.generateToken(user);

        AuthResponseDTO response = new AuthResponseDTO(
                token,
                user.getId(),
                user.getEmail(),
                user.getRole()
        );

        return ResponseEntity.ok(response);
    }
}