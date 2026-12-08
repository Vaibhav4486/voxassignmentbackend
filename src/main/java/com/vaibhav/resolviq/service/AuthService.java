package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.request.LoginRequestDTO;
import com.vaibhav.resolviq.dto.request.RegisterRequestDTO;
import com.vaibhav.resolviq.dto.response.AuthResponseDTO;
import com.vaibhav.resolviq.dto.response.UserResponseDTO;
import com.vaibhav.resolviq.entity.AgentWorkload;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.AgentWorkloadRepository;
import com.vaibhav.resolviq.repository.UserRepository;
import com.vaibhav.resolviq.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AgentWorkloadRepository agentWorkloadRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

   public UserResponseDTO register(RegisterRequestDTO request) {
    if (request.getName() == null || request.getName().isBlank())
        throw new RuntimeException("Name is required");
    if (request.getEmail() == null || request.getEmail().isBlank())
        throw new RuntimeException("Email is required");
    if (request.getPassword() == null || request.getPassword().length() < 6)
        throw new RuntimeException("Password must be at least 6 characters");
    if (userRepository.existsByEmail(request.getEmail().trim()))
        throw new RuntimeException("Email already taken");

    // Public sign-up can ONLY create employees. request.getRole() is ignored on purpose.
    User user = User.builder()
            .name(request.getName().trim())
            .email(request.getEmail().trim())
            .password(passwordEncoder.encode(request.getPassword()))
            .role("EMPLOYEE")
            .active(true)
            .build();
    userRepository.save(user);
    return mapToResponse(user);
}
    public AuthResponseDTO login(LoginRequestDTO request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String token = jwtUtil.generateToken(user.getEmail());

        return AuthResponseDTO.builder()
                .token(token)
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }

    private UserResponseDTO mapToResponse(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
