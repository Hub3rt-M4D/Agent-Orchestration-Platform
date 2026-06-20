package com.flabs.authorization_service.policy;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class AuthorizationPolicyController {

    private final AuthorizationPolicyService policyService;

    public AuthorizationPolicyController(AuthorizationPolicyService policyService) {
        this.policyService = policyService;
    }

    @GetMapping("/policies")
    public ResponseEntity<List<RoutePolicy>> findPolicies() {
        return ResponseEntity.ok(policyService.findPolicies());
    }

    @PostMapping("/authorize")
    public ResponseEntity<AuthorizationDecision> authorize(@RequestBody AuthorizationRequest request) {
        return ResponseEntity.ok(policyService.authorize(request));
    }
}
