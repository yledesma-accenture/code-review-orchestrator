package com.codereview.coderevieworchestrator.service;

import com.codereview.coderevieworchestrator.client.QualityAgentClient;
import com.codereview.coderevieworchestrator.client.SecurityAgentClient;
import com.codereview.coderevieworchestrator.dto.AgentReviewResult;
import com.codereview.coderevieworchestrator.dto.CodeReviewResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeReviewOrchestrationService {

    private final QualityAgentClient qualityAgentClient;
    private final SecurityAgentClient securityAgentClient;

    public CodeReviewResult reviewCode(String code) {
        log.info("Iniciando revisión de código con ambos agentes");


        AgentReviewResult quality = reviewQuality(code);
        AgentReviewResult security = reviewSecurity(code);

        String status =
                quality.status().equals("COMPLETED")
                        && security.status().equals("COMPLETED") ? "COMPLETED" : "PARTIAL";

        return new CodeReviewResult(status, quality, security);
    }

    private AgentReviewResult reviewQuality(String code) {
        try {
            String findings = qualityAgentClient.reviewCode(code);
            return new AgentReviewResult("QualityAgent", "COMPLETED", findings);
        } catch (Exception e) {
            log.error("Error en Quality Review Agente: ", e);
            return new AgentReviewResult("QualityAgent", "FAILED", "No se pudo completar el análisis de calidad.");
        }
    }

    private AgentReviewResult reviewSecurity(String code) {
        try {
            String findings = securityAgentClient.reviewCode(code);
            return new AgentReviewResult("SecurityAgent", "COMPLETED", findings);
        } catch (Exception e) {
            log.error("Error en Security Review Agente: ", e);
            return new AgentReviewResult("SecurityAgent", "FAILED", "No se pudo completar el análisis de seguridad.");
        }
    }


}
