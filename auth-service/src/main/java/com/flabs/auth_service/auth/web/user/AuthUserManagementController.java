package com.flabs.auth_service.auth.web.user;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class AuthUserManagementController {

    private final AuthUserManagementService userManagementService;

    public AuthUserManagementController(AuthUserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    public ResponseEntity<List<AuthUserResponse>> findAll() {
        return ResponseEntity.ok(userManagementService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuthUserResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(userManagementService.findById(id));
    }

    @PostMapping
    public ResponseEntity<AuthUserResponse> createUser(@RequestBody CreateAuthUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userManagementService.createUser(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AuthUserResponse> updateUser(
            @PathVariable UUID id,
            @RequestBody UpdateAuthUserRequest request) {
        return ResponseEntity.ok(userManagementService.updateUser(id, request));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<Void> setActive(@PathVariable UUID id, @RequestParam boolean active) {
        userManagementService.setActive(id, active);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        userManagementService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
