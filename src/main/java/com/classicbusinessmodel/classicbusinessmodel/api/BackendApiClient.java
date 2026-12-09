package com.classicbusinessmodel.classicbusinessmodel.api;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.StringJoiner;


/**
 * Single lightweight API gateway for all frontend modules (Employees, Orders, Products, Categories, etc.).
 * Provides {@link #restClient()} for Java services and forwards every browser {@code /api/**} call to backend.
 */
@RestController
public class BackendApiClient {

    private final RestClient restClient;
    private final String backendUrl;

    @Autowired
    public BackendApiClient(@Value("${app.backend.url:http://localhost:5000}") String backendUrl) {
        this(backendUrl, defaultBuilder());
    }

    public BackendApiClient(String backendUrl, RestClient.Builder builder) {
        this.backendUrl = backendUrl.replaceAll("/+$", "");
        this.restClient = builder.baseUrl(this.backendUrl).build();
    }

    private static RestClient.Builder defaultBuilder() {
        var factory = new SimpleClientHttpRequestFactory();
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

    /** Forwards any /api/** call from frontend HTML/JS to the backend server without browser CORS. */
    @RequestMapping("/api/**")
    public ResponseEntity<byte[]> proxyApi(HttpServletRequest req, @RequestBody(required = false) byte[] body) {
        try {
            var spec = restClient.method(HttpMethod.valueOf(req.getMethod())).uri(buildTargetUri(req));
            if (req.getContentType() != null && !req.getContentType().isBlank()) {
                spec.contentType(MediaType.parseMediaType(req.getContentType()));
            }
            if (body != null && body.length > 0) {
                spec.body(body);
            }
            return spec.exchange((r, res) -> ResponseEntity.status(res.getStatusCode())
                    .contentType(res.getHeaders().getContentType() != null ? res.getHeaders().getContentType() : MediaType.APPLICATION_JSON)
                    .body(res.getBody().readAllBytes()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(("{\"message\":\"Could not reach backend at " + backendUrl.replace("\"", "") + ".\"}").getBytes(StandardCharsets.UTF_8));
        }
    }

    private URI buildTargetUri(HttpServletRequest req) {
        String path = req.getRequestURI();
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }
        String query = req.getQueryString();
        if ((query == null || query.isBlank()) && !req.getParameterMap().isEmpty()) {
            var joiner = new StringJoiner("&");
            req.getParameterMap().forEach((k, vals) -> {
                for (String v : vals) {
                    joiner.add(URLEncoder.encode(k, StandardCharsets.UTF_8) + "=" + URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8));
                }
            });
            query = joiner.toString();
        }
        String raw = backendUrl + path + (query != null && !query.isBlank() ? "?" + query : "");
        return URI.create(raw.replace(" ", "%20"));
    }
}
