package com.flabs.ai_firewall.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.ai_firewall.service.FirewallAnalysisService;

@RestController
@RequestMapping("/api/firewall")
public class FirewallController {

    private final FirewallAnalysisService analysisService;

    public FirewallController(FirewallAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/workflows/analyze")
    public ResponseEntity<FirewallAnalysisResponse> analyzeWorkflow(@RequestBody FirewallAnalysisRequest request) {
        return ResponseEntity.ok(analysisService.analyze(request.withStage(FirewallStage.WORKFLOW_SAVE)));
    }

    @PostMapping("/nodes/analyze")
    public ResponseEntity<FirewallAnalysisResponse> analyzeNode(@RequestBody FirewallAnalysisRequest request) {
        FirewallStage stage = request.stage() == null ? FirewallStage.NODE_BEFORE_RUN : request.stage();
        return ResponseEntity.ok(analysisService.analyze(request.withStage(stage)));
    }

    @PostMapping("/executions/preflight")
    public ResponseEntity<FirewallAnalysisResponse> preflightExecution(@RequestBody FirewallAnalysisRequest request) {
        return ResponseEntity.ok(analysisService.analyze(request.withStage(FirewallStage.EXECUTION_START)));
    }

    @PostMapping("/outputs/analyze")
    public ResponseEntity<FirewallAnalysisResponse> analyzeOutput(@RequestBody FirewallAnalysisRequest request) {
        return ResponseEntity.ok(analysisService.analyze(request.withStage(FirewallStage.OUTPUT_AFTER_RUN)));
    }

    @PostMapping("/judge/evaluate")
    public ResponseEntity<FirewallAnalysisResponse> judge(@RequestBody FirewallAnalysisRequest request) {
        return ResponseEntity.ok(analysisService.analyze(request.withStage(FirewallStage.JUDGE_EVALUATION)));
    }
}
