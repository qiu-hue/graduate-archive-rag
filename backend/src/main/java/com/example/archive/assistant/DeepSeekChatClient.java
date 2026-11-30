package com.example.archive.assistant;

import com.example.archive.config.DeepSeekProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Component
@Slf4j
@RequiredArgsConstructor
public class DeepSeekChatClient {

    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;
    private volatile RestClient restClient;
    private volatile HttpClient streamHttpClient;

    @PostConstruct
    public void logConfiguration() {
        log.info("DeepSeek 智能客服配置: enabled={}, configured={}, model={}",
                properties.isEnabled(), isConfigured(), properties.getModel());
    }

    public Optional<String> completeJson(String systemPrompt, String userPrompt, int maxTokens) {
        if (!isConfigured()) return Optional.empty();
        try {
            Map<String, Object> request = requestBody(
                    systemPrompt,
                    userPrompt,
                    maxTokens,
                    false
            );

            Map<?, ?> response = client().post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(Map.class);
            return Optional.ofNullable(extractContent(response));
        } catch (RestClientResponseException error) {
            log.warn("DeepSeek 智能客服请求失败: HTTP {}", error.getStatusCode().value());
        } catch (Exception error) {
            log.warn("DeepSeek 智能客服调用失败: {}", error.getClass().getSimpleName());
        }
        return Optional.empty();
    }

    public void streamJson(
            String systemPrompt,
            String userPrompt,
            int maxTokens,
            Consumer<String> onContent
    ) {
        if (!isConfigured()) {
            throw new IllegalStateException("DeepSeek 未配置");
        }

        try {
            byte[] body = objectMapper.writeValueAsBytes(requestBody(
                    systemPrompt,
                    userPrompt,
                    maxTokens,
                    true
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(stripTrailingSlash(properties.getBaseUrl()) + "/chat/completions"))
                    .timeout(Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey().trim())
                    .header(HttpHeaders.ACCEPT, MediaType.TEXT_EVENT_STREAM_VALUE)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();

            HttpResponse<InputStream> response = streamClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                try (InputStream ignored = response.body()) {
                    log.warn("DeepSeek 流式请求失败: HTTP {}", response.statusCode());
                }
                throw new IllegalStateException("DeepSeek 流式请求失败");
            }

            try (InputStream input = response.body();
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(input, StandardCharsets.UTF_8)
                 )) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) continue;
                    String data = line.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) continue;

                    JsonNode root = objectMapper.readTree(data);
                    String content = root.path("choices")
                            .path(0)
                            .path("delta")
                            .path("content")
                            .asText("");
                    if (!content.isEmpty()) {
                        onContent.accept(content);
                    }
                }
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("DeepSeek 流式请求被中断", error);
        } catch (RestClientResponseException error) {
            log.warn("DeepSeek 流式请求失败: HTTP {}", error.getStatusCode().value());
            throw new IllegalStateException("DeepSeek 流式请求失败", error);
        } catch (Exception error) {
            log.warn("DeepSeek 流式调用失败: {}", error.getClass().getSimpleName());
            throw new IllegalStateException("DeepSeek 流式调用失败", error);
        }
    }

    private Map<String, Object> requestBody(
            String systemPrompt,
            String userPrompt,
            int maxTokens,
            boolean stream
    ) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", properties.getModel());
        request.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
        ));
        request.put("temperature", 0.1);
        request.put("max_tokens", maxTokens);
        request.put("stream", stream);
        request.put("thinking", Map.of("type", "disabled"));
        request.put("response_format", Map.of("type", "json_object"));
        return request;
    }

    public boolean isConfigured() {
        return properties.isEnabled()
                && StringUtils.hasText(properties.getApiKey())
                && !properties.getApiKey().trim().startsWith("在这里填写");
    }

    public String modelName() {
        return properties.getModel();
    }

    private String extractContent(Map<?, ?> response) {
        if (response == null) return null;
        Object choicesValue = response.get("choices");
        if (!(choicesValue instanceof List<?> choices) || choices.isEmpty()) return null;
        Object choiceValue = choices.get(0);
        if (!(choiceValue instanceof Map<?, ?> choice)) return null;
        Object messageValue = choice.get("message");
        if (!(messageValue instanceof Map<?, ?> message)) return null;
        Object content = message.get("content");
        return content == null ? null : String.valueOf(content);
    }

    private RestClient client() {
        RestClient current = restClient;
        if (current != null) return current;
        synchronized (this) {
            if (restClient == null) {
                SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
                int timeoutSeconds = Math.max(5, properties.getTimeoutSeconds());
                requestFactory.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
                requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
                restClient = RestClient.builder()
                        .baseUrl(stripTrailingSlash(properties.getBaseUrl()))
                        .requestFactory(requestFactory)
                        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey().trim())
                        .build();
            }
            return restClient;
        }
    }

    private HttpClient streamClient() {
        HttpClient current = streamHttpClient;
        if (current != null) return current;
        synchronized (this) {
            if (streamHttpClient == null) {
                int timeoutSeconds = Math.max(5, properties.getTimeoutSeconds());
                streamHttpClient = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(Math.min(10, timeoutSeconds)))
                        .build();
            }
            return streamHttpClient;
        }
    }

    private String stripTrailingSlash(String url) {
        if (!StringUtils.hasText(url)) return "https://api.deepseek.com";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
