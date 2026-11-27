package com.codereview.coderevieworchestrator.client;

import org.a2aproject.sdk.client.Client;
import org.a2aproject.sdk.client.TaskEvent;
import org.a2aproject.sdk.client.http.A2ACardResolver;
import org.a2aproject.sdk.client.http.JdkA2AHttpClient;
import org.a2aproject.sdk.client.transport.jsonrpc.JSONRPCTransport;
import org.a2aproject.sdk.client.transport.jsonrpc.JSONRPCTransportConfig;
import org.a2aproject.sdk.spec.AgentCard;
import org.a2aproject.sdk.spec.Message;
import org.a2aproject.sdk.spec.TextPart;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QualityAgentClient {

    @Value(("${agents.quality.servlet.url}"))
    private String qualityAgentUrl;

    @Value(("${agents.quality.servlet.context-path}"))
    private String qualityAgentContextPath;

    public AgentCard discoveryAgent() {
        A2ACardResolver resolver = A2ACardResolver.builder()
                .httpClient(new JdkA2AHttpClient())
                .baseUrl(qualityAgentUrl)
                .agentCardPath(qualityAgentContextPath)
                .build();

        return  resolver.getAgentCard();
    }

    public String reviewCode(String code) throws Exception {
        AgentCard agentCard = discoveryAgent();

        Message message = Message.builder()
                .messageId(UUID.randomUUID().toString())
                .role(Message.Role.ROLE_USER)
                .parts(List.of(new TextPart(code)))
                .build();

        CompletableFuture<String> response = new CompletableFuture<>();

        Client client = Client.builder(agentCard)
                .withTransport(
                        JSONRPCTransport.class,
                        new JSONRPCTransportConfig()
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
                client.sendMessage(message);
                return response.get(30, TimeUnit.SECONDS);
    }
}
