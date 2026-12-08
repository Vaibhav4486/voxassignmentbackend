package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.request.RegisterRequestDTO;
import com.vaibhav.resolviq.dto.response.UserResponseDTO;
import com.vaibhav.resolviq.entity.AgentWorkload;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.AgentWorkloadRepository;
import com.vaibhav.resolviq.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private static final List<String> ROLES = List.of("EMPLOYEE", "AGENT", "MANAGER");

    private final UserRepository userRepository;
    private final AgentWorkloadRepository agentWorkloadRepository;
    private final PasswordEncoder passwordEncoder;

    private void requireManager(User current) {
        if (current == null || !"MANAGER".equals(current.getRole()))
            throw new RuntimeException("Access denied: managers only");
    }

    public List<UserResponseDTO> listUsers(User current) {
        requireManager(current);
        return userRepository.findAll(Sort.by("id")).stream().map(this::toDto).toList();
    }

    @Transactional
    public UserResponseDTO createUser(RegisterRequestDTO req, User current) {
        requireManager(current);

        if (req.getName() == null || req.getName().isBlank())
            throw new RuntimeException("Name is required");
        if (req.getEmail() == null || req.getEmail().isBlank())
            throw new RuntimeException("Email is required");
        if (req.getPassword() == null || req.getPassword().length() < 6)
            throw new RuntimeException("Password must be at least 6 characters");

        String role = req.getRole() == null ? "" : req.getRole().trim().toUpperCase();
        if (!ROLES.contains(role))
            throw new RuntimeException("Invalid role. Must be EMPLOYEE, AGENT, or MANAGER");

        String email = req.getEmail().trim();
        if (userRepository.existsByEmail(email))
            throw new RuntimeException("Email already taken");

        User user = User.builder()
                .name(req.getName().trim())
                .email(email)
                .password(passwordEncoder.encode(req.getPassword()))
                .role(role)
                .active(true)
                .build();
        userRepository.save(user);

        // every AGENT needs a workload row for the assignment engine
        if ("AGENT".equals(role)) {
            agentWorkloadRepository.save(AgentWorkload.builder()
                    .agent(user)
                    .activeTicketCount(0)
                    .build());
        }
        return toDto(user);
    }

    @Transactional
    public UserResponseDTO setActive(Long id, boolean active, User current) {
        requireManager(current);
        User target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (target.getId().equals(current.getId()) && !active)
            throw new RuntimeException("You cannot deactivate your own account");
        target.setActive(active);
        userRepository.save(target);
        return toDto(target);
    }

    private UserResponseDTO toDto(User u) {
        return UserResponseDTO.builder()
                .id(u.getId())
                .name(u.getName())
                .email(u.getEmail())
                .role(u.getRole())
                .active(u.isActive())
                .createdAt(u.getCreatedAt())
                .build();
    }
}