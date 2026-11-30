package com.example.archive.assistant;

import com.example.archive.config.RagProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class RagInternalClient {

    private final RagProperties properties;
    private volatile RestClient restClient;

    public RagSearchResponse search(String query, String role, String currentRoute) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("语义检索服务未启用");
        }
        RagSearchRequest request = new RagSearchRequest(
                query,
                List.of(role, "ALL"),
                currentRoute,
                Math.max(1, properties.getTopK())
        );
        RagSearchResponse response = client().post()
                .uri("/internal/rag/search")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(RagSearchResponse.class);
        if (response == null) {
            throw new IllegalStateException("语义检索服务返回空结果");
        }
        return response;
    }

    public Map<String, Object> health() {
        if (!properties.isEnabled()) {
            return Map.of("enabled", false, "ready", false);
        }
        try {
            Map<?, ?> response = client().get()
                    .uri("/internal/rag/health")
                    .retrieve()
                    .body(Map.class);
            Object knowledgeCount = response == null ? 0 : response.get("knowledgeCount");
            Object model = response == null ? "" : response.get("model");
            return Map.of(
                    "enabled", true,
                    "ready", response != null && Boolean.TRUE.equals(response.get("ready")),
                    "knowledgeCount", knowledgeCount == null ? 0 : knowledgeCount,
                    "model", model == null ? "" : model
            );
        } catch (Exception error) {
            log.warn("语义检索健康检查失败: {}", error.getClass().getSimpleName());
            return Map.of("enabled", true, "ready", false);
        }
    }

    public Map<String, Object> rebuild(List<DynamicKnowledgeDocument> documents) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("语义检索服务未启用");
        }
        @SuppressWarnings("rawtypes")
        Map response = client().post()
                .uri("/internal/rag/rebuild")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new RagRebuildRequest(documents))
                .retrieve()
                .body(Map.class);
        if (response == null) {
            throw new IllegalStateException("语义检索服务重建索引后返回空结果");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("knowledgeCount", response.getOrDefault("knowledgeCount", 0));
        result.put("dynamicChunkCount", response.getOrDefault("dynamicChunkCount", 0));
        result.put("dimension", response.getOrDefault("dimension", 0));
        return result;
    }

    private RestClient client() {
        RestClient current = restClient;
        if (current != null) return current;
        synchronized (this) {
            if (restClient == null) {
                SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
                int timeout = Math.max(3, properties.getTimeoutSeconds());
                requestFactory.setConnectTimeout(Duration.ofSeconds(timeout));
                requestFactory.setReadTimeout(Duration.ofSeconds(timeout));
                restClient = RestClient.builder()
                        .baseUrl(stripTrailingSlash(properties.getBaseUrl()))
                        .requestFactory(requestFactory)
                        .build();
            }
            return restClient;
        }
    }

    private String stripTrailingSlash(String url) {
        if (!StringUtils.hasText(url)) return "http://127.0.0.1:8001";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public record RagRebuildRequest(List<DynamicKnowledgeDocument> documents) {
    }

    public record DynamicKnowledgeDocument(
            Long id,
            String title,
            String fileName,
            List<String> roles,
            String content,
            String effectiveAt,
            String expiresAt
    ) {
    }
}
