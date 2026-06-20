package com.flabs.workflow_service.firewall;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ai-firewall", url = "${ai-firewall.url:}", path = "/api/firewall")
public interface AiFirewallClient {

    @PostMapping("/workflows/analyze")
    FirewallAnalysisResponse analyzeWorkflow(@RequestBody FirewallAnalysisRequest request);

    @PostMapping("/nodes/analyze")
    FirewallAnalysisResponse analyzeNode(@RequestBody FirewallAnalysisRequest request);
}
