package com.classicbusinessmodel.classicbusinessmodel.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Single centralized gateway knowing the backend base URL and calling backend APIs server-side.
 */
@Component
public class BackendApiClient {

    private final RestClient restClient;
    private final String backendUrl;

    @Autowired
    public BackendApiClient(@Value("${app.backend.url:http://localhost:5000}") String backendUrl) {
        this(backendUrl, defaultClientBuilder());
    }

    public BackendApiClient(String backendUrl, RestClient.Builder builder) {
        this.backendUrl = backendUrl.replaceAll("/+$", "");
        this.restClient = builder.baseUrl(this.backendUrl).build();
    }

    private static RestClient.Builder defaultClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(factory);
    }

    public RestClient restClient() {
        return restClient;
    }

    public String getBackendUrl() {
        return backendUrl;
    }

    /**
     * Forwards same-origin /api/** calls from the UI to the backend server without triggering browser CORS.
     */
    public ResponseEntity<byte[]> forward(
            HttpMethod method,
            String requestPath,
            String queryString,
            String acceptHeader,
            MediaType contentType,
            byte[] requestBody) {

        String normalizedPath = (requestPath != null && requestPath.startsWith("/"))
                ? requestPath
                : "/" + (requestPath == null ? "" : requestPath);
        String rawTarget = backendUrl + normalizedPath
                + (queryString != null && !queryString.isBlank() ? "?" + queryString : "");
        URI targetUri = URI.create(rawTarget.replace(" ", "%20"));

        try {
            RestClient.RequestBodySpec spec = restClient.method(method).uri(targetUri);
            if (acceptHeader != null && !acceptHeader.isBlank()) {
                spec.header(HttpHeaders.ACCEPT, acceptHeader);
            } else {
                spec.accept(MediaType.APPLICATION_JSON);
            }
            if (contentType != null) {
                spec.contentType(contentType);
            }
            if (requestBody != null && requestBody.length > 0) {
                spec.body(requestBody);
            }

            return spec.exchange((req, res) -> {
                byte[] responseBody = res.getBody().readAllBytes();
                HttpHeaders outHeaders = new HttpHeaders();
                if (res.getHeaders().getContentType() != null) {
                    outHeaders.setContentType(res.getHeaders().getContentType());
                }
                return ResponseEntity.status(res.getStatusCode())
                        .headers(outHeaders)
                        .body(responseBody);
            });
        } catch (Exception ex) {
            byte[] errorPayload = ("{\"message\":\"Could not reach backend at "
                    + backendUrl.replace("\"", "") + ".\"}")
                    .getBytes(StandardCharsets.UTF_8);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorPayload);
        }
    }
}
