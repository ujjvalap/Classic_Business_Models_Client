package com.classicbusinessmodel.classicbusinessmodel.api;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Proxies all /api/** calls from frontend JavaScript modules to the configured backend server.
 */
@RestController
public class BackendApiProxyController {

    private final BackendApiClient backendApiClient;

    public BackendApiProxyController(BackendApiClient backendApiClient) {
        this.backendApiClient = backendApiClient;
    }

    @RequestMapping("/api/**")
    public ResponseEntity<byte[]> proxyApiRequest(
            HttpServletRequest request,
            @RequestBody(required = false) byte[] body) {

        String path = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path != null && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }

        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        String queryString = resolveQueryString(request, method);
        MediaType contentType = parseContentType(request.getContentType());

        return backendApiClient.forward(
                method,
                path,
                queryString,
                request.getHeader(HttpHeaders.ACCEPT),
                contentType,
                body
        );
    }

    private String resolveQueryString(HttpServletRequest request, HttpMethod method) {
        String rawQuery = request.getQueryString();
        if (rawQuery != null && !rawQuery.isBlank()) {
            return rawQuery;
        }
        if ((method == HttpMethod.GET || method == HttpMethod.DELETE) && !request.getParameterMap().isEmpty()) {
            StringJoiner joiner = new StringJoiner("&");
            for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
                String encodedKey = URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8);
                for (String value : entry.getValue()) {
                    joiner.add(encodedKey + "=" + URLEncoder.encode(value != null ? value : "", StandardCharsets.UTF_8));
                }
            }
            return joiner.toString();
        }
        return null;
    }

    private MediaType parseContentType(String rawContentType) {
        if (rawContentType == null || rawContentType.isBlank()) {
            return null;
        }
        try {
            return MediaType.parseMediaType(rawContentType);
        } catch (Exception ignored) {
            return null;
        }
    }
}
