package com.vaibhav.resolviq.controller;

import com.vaibhav.resolviq.dto.request.RegisterRequestDTO;
import com.vaibhav.resolviq.dto.request.SetActiveRequestDTO;
import com.vaibhav.resolviq.dto.response.UserResponseDTO;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.service.UserAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping
    public ResponseEntity<List<UserResponseDTO>> list(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(userAdminService.listUsers(currentUser));
    }

    @PostMapping
    public ResponseEntity<UserResponseDTO> create(@RequestBody RegisterRequestDTO request,
                                                  @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userAdminService.createUser(request, currentUser));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<UserResponseDTO> setActive(@PathVariable Long id,
                                                     @RequestBody SetActiveRequestDTO body,
                                                     @AuthenticationPrincipal User currentUser) {
        boolean active = body.getActive() == null || body.getActive();
        return ResponseEntity.ok(userAdminService.setActive(id, active, currentUser));
    }
}