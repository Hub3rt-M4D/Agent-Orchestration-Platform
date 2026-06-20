package com.flabs.admin_service.access.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.admin_service.access.domain.Authority;
import com.flabs.admin_service.access.service.AuthorityService;

@RestController
@RequestMapping("/authorities")
public class AuthorityController {

    private final AuthorityService authorityService;

    public AuthorityController(AuthorityService authorityService) {
        this.authorityService = authorityService;
    }

    @PostMapping
    public ResponseEntity<Authority> createAuthority(@RequestBody CreateAuthorityRequest request) {
        Authority created = authorityService.createAuthority(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<Authority>> findAll() {
        return ResponseEntity.ok(authorityService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Authority> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(authorityService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Authority> updateAuthority(@PathVariable UUID id, @RequestBody UpdateAuthorityRequest request) {
        return ResponseEntity.ok(authorityService.updateAuthority(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAuthority(@PathVariable UUID id) {
        authorityService.deleteAuthority(id);
        return ResponseEntity.noContent().build();
    }
}
