package com.codereview.coderevieworchestrator.config;

import org.a2aproject.sdk.client.http.A2AHttpClient;
import org.a2aproject.sdk.client.http.A2AHttpResponse;
import org.a2aproject.sdk.client.http.ServerSentEvent;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class Http11A2AClient implements A2AHttpClient {
    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();

    @Override
    public PostBuilder createPost() {
        return new Http11PostBuilder();
    }

    @Override
    public GetBuilder createGet() {
        throw new UnsupportedOperationException("GET no implementado");
    }

    @Override
    public DeleteBuilder createDelete() {
        throw new UnsupportedOperationException("DELETE no implementado");
    }

    private class Http11PostBuilder implements PostBuilder {
        private String url;
        private String body;
        private final Map<String, String> headers = new HashMap<>();

        @Override
        public PostBuilder url(String url) {
            this.url = url;
            return this;
        }

        @Override
        public PostBuilder body(String body) {
            this.body = body;
            return this;
        }

        @Override
        public PostBuilder addHeader(String name, String value) {
            headers.put(name, value);
            return this;
        }

        @Override
        public PostBuilder addHeaders(Map<String, String> values) {
            if (values != null) {
                headers.putAll(values);
            }
            return this;
        }

        @Override
        public A2AHttpResponse post() throws IOException, InterruptedException {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .version(HttpClient.Version.HTTP_1_1)
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers
                            .ofString(body, StandardCharsets.UTF_8));

            headers.forEach(builder::header);

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            return new A2AHttpResponse() {
                @Override
                public int status() {
                    return response.statusCode();
                }

                @Override
                public boolean success() {
                    return status() >= 200 && status() < 300;
                }

                @Override
                public String body() {
                    return response.body();
                }
            };
        }

        @Override
        public CompletableFuture<Void> postAsyncSSE(Consumer<ServerSentEvent> onMessage, Consumer<Throwable> onError, Runnable onComplete) {
            throw new UnsupportedOperationException("POST SSE no implementado");
        }
    }
}
