package com.codereview.coderevieworchestrator.client;

import io.a2a.client.Client;
import io.a2a.client.TaskEvent;
import io.a2a.client.http.A2ACardResolver;
import io.a2a.client.http.JdkA2AHttpClient;
import io.a2a.client.transport.jsonrpc.JSONRPCTransport;
import io.a2a.client.transport.jsonrpc.JSONRPCTransportConfig;
import io.a2a.spec.AgentCard;
import io.a2a.spec.Message;
import io.a2a.spec.TextPart;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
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
        A2ACardResolver resolver = new A2ACardResolver(
                new JdkA2AHttpClient(),
                qualityAgentUrl,
                qualityAgentContextPath,
                null);

        return  resolver.getAgentCard();
    }

    public String reviewCode(String code) throws Exception {
        AgentCard agentCard = discoveryAgent();

        Message message = new Message.Builder()
                .role(Message.Role.USER)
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
                client.sendMessage(message);
                return response.get(30, TimeUnit.SECONDS);
    }
}
