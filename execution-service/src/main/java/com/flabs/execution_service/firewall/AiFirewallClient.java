package com.flabs.execution_service.firewall;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ai-firewall", url = "${ai-firewall.url:}", path = "/api/firewall")
public interface AiFirewallClient {

    @PostMapping("/executions/preflight")
    FirewallAnalysisResponse preflightExecution(@RequestBody FirewallAnalysisRequest request);

    @PostMapping("/nodes/analyze")
    FirewallAnalysisResponse analyzeNode(@RequestBody FirewallAnalysisRequest request);

    @PostMapping("/outputs/analyze")
    FirewallAnalysisResponse analyzeOutput(@RequestBody FirewallAnalysisRequest request);
}
