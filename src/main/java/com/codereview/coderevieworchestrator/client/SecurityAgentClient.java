package com.codereview.coderevieworchestrator.client;

import com.codereview.coderevieworchestrator.config.Http11A2AClient;
import org.a2aproject.sdk.client.Client;
import org.a2aproject.sdk.client.TaskEvent;
import org.a2aproject.sdk.client.http.A2ACardResolver;
import org.a2aproject.sdk.client.http.JdkA2AHttpClient;
import org.a2aproject.sdk.client.transport.jsonrpc.JSONRPCTransport;
import org.a2aproject.sdk.client.transport.jsonrpc.JSONRPCTransportConfig;
import org.a2aproject.sdk.spec.AgentCard;
import org.a2aproject.sdk.spec.Message;
import org.a2aproject.sdk.spec.TextPart;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class SecurityAgentClient {

    @Value("${agents.security.servlet.url}")
    private String securityAgentUrl;

    @Value("${agents.security.servlet.context-path}")
    private String securityAgentContextPath;

    public AgentCard discoveryAgent() {
        A2ACardResolver resolver = A2ACardResolver.builder()
                .httpClient(new JdkA2AHttpClient())
                .baseUrl(securityAgentUrl)
                .agentCardPath(securityAgentContextPath)
                .build();

        return  resolver.getAgentCard();
    }

    public String reviewCode(String code) throws Exception {
        AgentCard agentCard = discoveryAgent();

        log.info("Security Agent descubierto: {}", agentCard.name());

        Message message = Message.builder()
                .messageId(UUID.randomUUID().toString())
                .role(Message.Role.ROLE_USER)
                .parts(new TextPart(code))
                .build();

        CompletableFuture<String> response = new CompletableFuture<>();

        Client client = Client.builder(agentCard)
                .withTransport(
                        JSONRPCTransport.class,
                        new JSONRPCTransportConfig(new Http11A2AClient())
                )
                .addConsumers(List.of((event, card) -> {
                    if (event instanceof TaskEvent taskEvent) {
                        var task = taskEvent.getTask();

                        if (task.artifacts() != null
                                && !task.artifacts().isEmpty()) {
                            String findings = task.artifacts()
                                    .stream()
                                    .flatMap(a -> a.parts().stream())
                                    .filter(TextPart.class::isInstance)
                                    .map(TextPart.class::cast)
                                    .map(TextPart::text)
                                    .collect(Collectors.joining("\n"));
                            response.complete(findings);
                        }
                    }
                }))
                .build();
        try {
            client.sendMessage(message);
        } catch (Exception e) {
            log.error("Error occurred while sending message to security agent", e);
        }

        return response.get(30, TimeUnit.SECONDS);
    }
}
