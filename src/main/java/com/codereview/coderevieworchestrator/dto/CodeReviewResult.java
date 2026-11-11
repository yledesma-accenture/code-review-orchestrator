package com.codereview.coderevieworchestrator.dto;

public record CodeReviewResult(String status,
                               AgentReviewResult quality,
                               AgentReviewResult security) {
}
