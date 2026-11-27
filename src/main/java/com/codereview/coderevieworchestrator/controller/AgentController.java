package com.codereview.coderevieworchestrator.controller;

import com.codereview.coderevieworchestrator.client.QualityAgentClient;
import com.codereview.coderevieworchestrator.client.SecurityAgentClient;
import org.a2aproject.sdk.spec.AgentCard;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agents")
public class AgentController {
    private final QualityAgentClient qualityAgentClient;
    private final SecurityAgentClient securityAgentClient;

    public AgentController(QualityAgentClient qualityAgentClient, SecurityAgentClient securityAgentClient) {
        this.qualityAgentClient = qualityAgentClient;
        this.securityAgentClient = securityAgentClient;
    }

    @PostMapping("/quality")
    public AgentCard getQualityAgent() {
        return qualityAgentClient.discoveryAgent();
    }

    @PostMapping("/security")
    public AgentCard getSecurityAgent() {
        return securityAgentClient.discoveryAgent();
    }
}
