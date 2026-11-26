package com.codereview.coderevieworchestrator.service;

import com.codereview.coderevieworchestrator.client.QualityAgentClient;
import com.codereview.coderevieworchestrator.client.SecurityAgentClient;
import com.codereview.coderevieworchestrator.dto.AgentReviewResult;
import com.codereview.coderevieworchestrator.dto.CodeReviewResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeReviewOrchestrationService {

    private final QualityAgentClient qualityAgentClient;
    private final SecurityAgentClient securityAgentClient;

    public CodeReviewResult reviewCode(String code) {
        log.info("Iniciando revisión de código con ambos agentes");

        try(ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor()) {

            CompletableFuture<AgentReviewResult> qualityFuture = CompletableFuture.supplyAsync(() -> reviewQuality(code), executorService);
            CompletableFuture<AgentReviewResult> securityFuture = CompletableFuture.supplyAsync(() -> reviewSecurity(code), executorService);

            AgentReviewResult quality = qualityFuture.join();
            AgentReviewResult security = securityFuture.join();

            String status =
                    quality.status().equals("COMPLETED")
                            && security.status().equals("COMPLETED") ? "COMPLETED" : "PARTIAL";

            return new CodeReviewResult(status, quality, security);
        } catch (Exception e) {
            log.error("Error durante la revisión de código con ambos agentes: ", e);
            return new CodeReviewResult("FAILED",
                    new AgentReviewResult("QualityAgent", "FAILED", "No se pudo completar el análisis de calidad."),
                    new AgentReviewResult("SecurityAgent", "FAILED", "No se pudo completar el análisis de seguridad."));
        }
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
