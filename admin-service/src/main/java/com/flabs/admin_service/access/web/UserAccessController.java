package com.flabs.admin_service.access.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.admin_service.access.domain.Authority;
import com.flabs.admin_service.access.domain.Department;
import com.flabs.admin_service.access.domain.Role;
import com.flabs.admin_service.access.service.AccessAssignmentService;

@RestController
@RequestMapping("/users/{userId}")
public class UserAccessController {

    private final AccessAssignmentService assignmentService;

    public UserAccessController(AccessAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping("/roles/{roleId}")
    public ResponseEntity<Role> assignRole(
            @PathVariable UUID userId,
            @PathVariable UUID roleId,
            @RequestBody(required = false) AssignAccessRequest request) {
        return ResponseEntity.ok(assignmentService.assignRoleToUser(userId, roleId, request));
    }

    @GetMapping("/roles")
    public ResponseEntity<List<Role>> findRoles(@PathVariable UUID userId) {
        return ResponseEntity.ok(assignmentService.findUserRoles(userId));
    }

    @DeleteMapping("/roles/{roleId}")
    public ResponseEntity<Void> removeRole(
            @PathVariable UUID userId,
            @PathVariable UUID roleId) {
        assignmentService.removeRoleFromUser(userId, roleId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/authorities/{authorityId}")
    public ResponseEntity<Authority> assignAuthority(
            @PathVariable UUID userId,
            @PathVariable UUID authorityId,
            @RequestBody(required = false) AssignAccessRequest request) {
        return ResponseEntity.ok(assignmentService.assignAuthorityToUser(userId, authorityId, request));
    }

    @GetMapping("/authorities")
    public ResponseEntity<List<Authority>> findAuthorities(@PathVariable UUID userId) {
        return ResponseEntity.ok(assignmentService.findUserAuthorities(userId));
    }

    @DeleteMapping("/authorities/{authorityId}")
    public ResponseEntity<Void> removeAuthority(
            @PathVariable UUID userId,
            @PathVariable UUID authorityId) {
        assignmentService.removeAuthorityFromUser(userId, authorityId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/departments/{departmentId}")
    public ResponseEntity<Department> assignDepartment(
            @PathVariable UUID userId,
            @PathVariable UUID departmentId,
            @RequestBody(required = false) AssignAccessRequest request) {
        return ResponseEntity.ok(assignmentService.assignDepartmentToUser(userId, departmentId, request));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<Department>> findDepartments(@PathVariable UUID userId) {
        return ResponseEntity.ok(assignmentService.findUserDepartments(userId));
    }

    @DeleteMapping("/departments/{departmentId}")
    public ResponseEntity<Void> removeDepartment(
            @PathVariable UUID userId,
            @PathVariable UUID departmentId) {
        assignmentService.removeDepartmentFromUser(userId, departmentId);
        return ResponseEntity.noContent().build();
    }
}
