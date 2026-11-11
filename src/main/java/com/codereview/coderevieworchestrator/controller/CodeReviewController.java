package com.codereview.coderevieworchestrator.controller;

import com.codereview.coderevieworchestrator.client.QualityAgentClient;
import com.codereview.coderevieworchestrator.client.SecurityAgentClient;
import com.codereview.coderevieworchestrator.dto.CodeReviewResult;
import com.codereview.coderevieworchestrator.service.CodeReviewOrchestrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor()
public class CodeReviewController {
    private final QualityAgentClient qualityAgentClient;
    private final SecurityAgentClient securityAgentClient;
    private final CodeReviewOrchestrationService codeReviewOrchestrationService;

    @PostMapping(path = "/quality",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.TEXT_PLAIN_VALUE)
    public String reviewCode(@RequestBody String code) throws Exception {
        return qualityAgentClient.reviewCode(code);
    }

    @PostMapping(path = "/security",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.TEXT_PLAIN_VALUE)
    public String reviewSecurity(@RequestBody String code) throws Exception {
        return securityAgentClient.reviewCode(code);
    }

    @PostMapping(path = "/all",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public CodeReviewResult reviewAll(@RequestBody String code){
        return codeReviewOrchestrationService.reviewCode(code);
    }

}
