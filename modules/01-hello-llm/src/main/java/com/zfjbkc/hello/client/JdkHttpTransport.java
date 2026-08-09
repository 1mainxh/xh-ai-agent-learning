package com.zfjbkc.hello.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;

public final class JdkHttpTransport implements HttpTransport {

    private final HttpClient httpClient;
    private final String apiKey;
    private final Duration timeout;

    public JdkHttpTransport(String apiKey) {
        this(apiKey, Duration.ofSeconds(120));
    }

    public JdkHttpTransport(String apiKey, Duration timeout) {
        this.apiKey = apiKey;
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    @Override
    public HttpResponse exchange(String url, String jsonBody, boolean expectStream) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", expectStream ? "text/event-stream" : "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        try {
            java.net.http.HttpResponse<InputStream> response = httpClient.send(
                    request,
                    java.net.http.HttpResponse.BodyHandlers.ofInputStream()
            );
            return new HttpResponse(response.statusCode(), response.body(), expectStream);
        } catch (IOException e) {
            throw new IllegalStateException("HTTP call failed: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTTP call interrupted", e);
        }
    }
}
