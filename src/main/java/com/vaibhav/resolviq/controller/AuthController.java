package com.vaibhav.resolviq.controller;

import com.vaibhav.resolviq.dto.request.LoginRequestDTO;
import com.vaibhav.resolviq.dto.request.RegisterRequestDTO;
import com.vaibhav.resolviq.dto.response.AuthResponseDTO;
import com.vaibhav.resolviq.dto.response.UserResponseDTO;
import com.vaibhav.resolviq.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> register(@RequestBody RegisterRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
