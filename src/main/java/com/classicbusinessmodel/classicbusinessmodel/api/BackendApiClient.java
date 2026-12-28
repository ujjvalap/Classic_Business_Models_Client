package com.classicbusinessmodel.classicbusinessmodel.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Central HTTP client and typed JSON unwrapping helper shared across all module ApiServices.
 */
@Component
public class BackendApiClient {

    private static final ObjectMapper JSON = JsonMapper.builder().build();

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
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(12));
        return RestClient.builder().requestFactory(factory);
    }

    public RestClient restClient() {
        return restClient;
    }

    public String getBackendUrl() {
        return backendUrl;
    }

    /** Reads a JSON array, Spring Page ("content"), or wrapped ("data") response into a typed List. */
    public <T> List<T> getList(String uri, Class<T> elementType, Object... uriVars) {
        JsonNode root = restClient.get()
                .uri(uri, uriVars)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        return readList(root, elementType);
    }

    /** Reads either a direct JSON object or a { "data": { ... } } response into a typed DTO. */
    public <T> T getOne(String uri, Class<T> type, Object... uriVars) {
        JsonNode root = restClient.get()
                .uri(uri, uriVars)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        return readObject(root, type);
    }

    public <T> List<T> readList(JsonNode root, Class<T> elementType) {
        if (root == null || root.isNull()) {
            return List.of();
        }
        JsonNode arrayNode = root.isArray() ? root : root.get("content");
        if (arrayNode == null || !arrayNode.isArray()) {
            arrayNode = root.get("data");
        }
        if (arrayNode == null || !arrayNode.isArray()) {
            return List.of();
        }
        List<T> items = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            if (item != null && !item.isNull()) {
                items.add(JSON.treeToValue(item, elementType));
            }
        }
        return items;
    }

    public <T> T readObject(JsonNode root, Class<T> type) {
        JsonNode target = unwrapNode(root);
        if (target == null || target.isNull() || target.isMissingNode()) {
            return null;
        }
        return JSON.treeToValue(target, type);
    }

    public JsonNode unwrapNode(JsonNode root) {
        if (root == null || root.isNull()) {
            return null;
        }
        JsonNode current = root.isArray() && !root.isEmpty() ? root.get(0) : root;
        if (current != null && current.isObject() && current.has("data") && current.get("data").isObject()) {
            current = current.get("data");
        }
        return current;
    }

    public <T> T convert(JsonNode node, Class<T> type) {
        if (node == null || node.isNull()) {
            return null;
        }
        return JSON.treeToValue(node, type);
    }

    /** Extracts a readable validation or API error message from a failed backend HTTP call. */
    public String extractErrorMessage(Exception ex, String fallback) {
        if (ex instanceof RestClientResponseException resEx) {
            try {
                Map<?, ?> bodyMap = resEx.getResponseBodyAs(Map.class);
                String fromMap = extractMessageFromErrorMap(bodyMap);
                if (!fromMap.isBlank()) {
                    return fromMap;
                }
            } catch (Exception ignored) {
                // Fall back to plain response text when body is not JSON
            }
            String raw = resEx.getResponseBodyAsString();
            if (raw != null && !raw.isBlank() && !raw.trim().startsWith("<")) {
                String trimmed = raw.trim();
                return trimmed.length() > 200 ? trimmed.substring(0, 200) : trimmed;
            }
        }
        return fallback;
    }

    private String extractMessageFromErrorMap(Map<?, ?> bodyMap) {
        if (bodyMap == null || bodyMap.isEmpty()) {
            return "";
        }
        Object errorsObj = bodyMap.get("errors");
        if (errorsObj instanceof Map<?, ?> errors && !errors.isEmpty()) {
            List<String> details = new ArrayList<>();
            errors.values().forEach(v -> {
                if (v != null && !v.toString().isBlank()) {
                    details.add(v.toString().trim());
                }
            });
            if (!details.isEmpty()) {
                return String.join(", ", details);
            }
        }
        Object message = bodyMap.get("message");
        if (message != null && !message.toString().isBlank()) {
            return message.toString().trim();
        }
        Object detail = bodyMap.get("detail");
        return detail != null ? detail.toString().trim() : "";
    }
}
