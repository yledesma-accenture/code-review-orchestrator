package com.codereview.coderevieworchestrator.client;

import com.codereview.coderevieworchestrator.config.Http11A2AClient;
import io.a2a.client.Client;
import io.a2a.client.TaskEvent;
import io.a2a.client.http.A2ACardResolver;
import io.a2a.client.http.JdkA2AHttpClient;
import io.a2a.client.transport.jsonrpc.JSONRPCTransport;
import io.a2a.client.transport.jsonrpc.JSONRPCTransportConfig;
import io.a2a.spec.AgentCard;
import io.a2a.spec.Message;
import io.a2a.spec.TextPart;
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
        A2ACardResolver resolver = new A2ACardResolver(
                new JdkA2AHttpClient(),
                securityAgentUrl,
                securityAgentContextPath,
                null);

        return  resolver.getAgentCard();
    }

    public String reviewCode(String code) throws Exception {
        AgentCard agentCard = discoveryAgent();

        log.info("Security Agent descubierto: {}", agentCard.name());

        Message message = new Message.Builder()
                .messageId(UUID.randomUUID().toString())
                .role(Message.Role.USER)
                .parts(List.of(new TextPart(code)))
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

                        if (task.getArtifacts() != null
                                && !task.getArtifacts().isEmpty()) {
                            String findings = task.getArtifacts()
                                    .stream()
                                    .flatMap(a -> a.parts().stream())
                                    .filter(TextPart.class::isInstance)
                                    .map(TextPart.class::cast)
                                    .map(TextPart::getText)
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
