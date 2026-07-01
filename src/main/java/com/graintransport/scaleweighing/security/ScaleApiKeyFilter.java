package com.graintransport.scaleweighing.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graintransport.scaleweighing.scale.Scale;
import com.graintransport.scaleweighing.scale.ScaleRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Validates that requests to the weighing ingestion endpoint come from an authorized
 * scale, identified by the X-Scale-Api-Key header and the "id" field in the payload.
 * Only applies to the /api/v1/ingest prefix, leaving the other endpoints (CRUD,
 * reports) outside this filter.
 */
@Component
public class ScaleApiKeyFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-Scale-Api-Key";
    private static final String INGEST_PATH_PREFIX = "/api/v1/ingest";

    private final ScaleRepository scaleRepository;
    private final ApiKeyHasher apiKeyHasher;
    private final ObjectMapper objectMapper;

    public ScaleApiKeyFilter(ScaleRepository scaleRepository, ApiKeyHasher apiKeyHasher, ObjectMapper objectMapper) {
        this.scaleRepository = scaleRepository;
        this.apiKeyHasher = apiKeyHasher;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(INGEST_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request);

        String apiKey = request.getHeader(API_KEY_HEADER);
        if (apiKey == null || apiKey.isBlank()) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing X-Scale-Api-Key header");
            return;
        }

        Optional<String> scaleIdFromBody = extractScaleId(wrappedRequest);
        if (scaleIdFromBody.isEmpty()) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Missing 'id' field or invalid payload");
            return;
        }

        Optional<Scale> scale = scaleRepository.findById(scaleIdFromBody.get());
        if (scale.isEmpty()) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Unknown scale: " + scaleIdFromBody.get());
            return;
        }

        if (!scale.get().isActive()) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "Inactive scale: " + scaleIdFromBody.get());
            return;
        }

        if (!apiKeyHasher.matches(apiKey, scale.get().getApiKeyHash())) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "Invalid API key for the given scale");
            return;
        }

        filterChain.doFilter(wrappedRequest, response);
    }

    private Optional<String> extractScaleId(CachedBodyHttpServletRequest wrappedRequest) {
        try {
            byte[] body = wrappedRequest.getCachedBody();
            if (body.length == 0) {
                return Optional.empty();
            }
            JsonNode node = objectMapper.readTree(new String(body, StandardCharsets.UTF_8));
            JsonNode idNode = node.get("id");
            if (idNode == null || idNode.isNull() || idNode.asText().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(idNode.asText());
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":%d,\"message\":\"%s\"}".formatted(status, message));
    }
}
