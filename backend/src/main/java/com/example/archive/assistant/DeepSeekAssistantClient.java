package com.example.archive.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class DeepSeekAssistantClient {

    private final DeepSeekChatClient chatClient;
    private final ObjectMapper objectMapper;

    public boolean isConfigured() {
        return chatClient.isConfigured();
    }

    public String modelName() {
        return chatClient.modelName();
    }

    public Optional<AiAnswer> answer(String systemPrompt, String userPrompt) {
        return chatClient.completeJson(systemPrompt, userPrompt, 1600)
                .flatMap(content -> parse(content));
    }

    public Optional<AiAnswer> streamAnswer(
            String systemPrompt,
            String userPrompt,
            Consumer<String> onAnswerDelta
    ) {
        StringBuilder content = new StringBuilder();
        AnswerFieldExtractor extractor = new AnswerFieldExtractor();
        try {
            chatClient.streamJson(systemPrompt, userPrompt, 1600, chunk -> {
                content.append(chunk);
                String delta = extractor.append(chunk);
                if (StringUtils.hasText(delta)) {
                    onAnswerDelta.accept(delta);
                }
            });
        } catch (RuntimeException error) {
            return Optional.empty();
        }
        return parse(content.toString());
    }

    private Optional<AiAnswer> parse(String content) {
        try {
            JsonNode root = objectMapper.readTree(stripCodeFence(content));
            if (!root.isObject()) return Optional.empty();

            String answer = limit(text(root.get("answer")), 1600);
            if (!StringUtils.hasText(answer)) return Optional.empty();

            List<String> steps = stringList(root.get("steps"), 6, 180);
            List<String> sourceIds = stringList(root.get("sourceIds"), 6, 100);
            List<String> relatedQuestions = stringList(root.get("relatedQuestions"), 4, 160);
            double confidence = Math.max(0, Math.min(1, root.path("confidence").asDouble(0)));
            String suggestedRoute = limit(text(root.get("suggestedRoute")), 200);
            if (StringUtils.hasText(suggestedRoute)
                    && (!suggestedRoute.startsWith("/") || suggestedRoute.startsWith("//"))) {
                suggestedRoute = "";
            }

            return Optional.of(new AiAnswer(
                    answer,
                    steps,
                    sourceIds,
                    confidence,
                    suggestedRoute,
                    root.path("needClarification").asBoolean(false),
                    relatedQuestions
            ));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private List<String> stringList(JsonNode node, int maxItems, int maxLength) {
        List<String> values = new ArrayList<>();
        if (node == null || !node.isArray()) return values;
        for (JsonNode item : node) {
            String value = limit(item.asText(""), maxLength);
            if (StringUtils.hasText(value) && !values.contains(value)) {
                values.add(value);
            }
            if (values.size() >= maxItems) break;
        }
        return values;
    }

    private String stripCodeFence(String content) {
        String cleaned = content == null ? "" : content.trim();
        if (cleaned.startsWith("```")) {
            int firstLineEnd = cleaned.indexOf('\n');
            if (firstLineEnd >= 0) cleaned = cleaned.substring(firstLineEnd + 1);
            int closingFence = cleaned.lastIndexOf("```");
            if (closingFence >= 0) cleaned = cleaned.substring(0, closingFence);
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        return start >= 0 && end > start ? cleaned.substring(start, end + 1) : cleaned;
    }

    private String text(JsonNode node) {
        return node == null || node.isNull() ? "" : node.asText("");
    }

    private String limit(String value, int maxLength) {
        if (!StringUtils.hasText(value)) return "";
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    public record AiAnswer(
            String answer,
            List<String> steps,
            List<String> sourceIds,
            double confidence,
            String suggestedRoute,
            boolean needClarification,
            List<String> relatedQuestions
    ) {
    }

    private static final class AnswerFieldExtractor {
        private static final Pattern ANSWER_FIELD =
                Pattern.compile("\"answer\"\\s*:\\s*\"");

        private final StringBuilder raw = new StringBuilder();
        private boolean fieldFound;
        private int fieldStart = -1;
        private int emittedLength;

        String append(String chunk) {
            raw.append(chunk);
            if (!fieldFound) {
                Matcher matcher = ANSWER_FIELD.matcher(raw);
                if (!matcher.find()) return "";
                fieldFound = true;
                fieldStart = matcher.end();
            }

            String decoded = decodeStringPrefix(raw, fieldStart);
            if (decoded.length() <= emittedLength) return "";
            String delta = decoded.substring(emittedLength);
            emittedLength = decoded.length();
            return delta;
        }

        private String decodeStringPrefix(StringBuilder source, int start) {
            StringBuilder result = new StringBuilder();
            for (int index = start; index < source.length(); index++) {
                char current = source.charAt(index);
                if (current == '"') break;
                if (current != '\\') {
                    result.append(current);
                    continue;
                }
                if (index + 1 >= source.length()) break;
                char escaped = source.charAt(index + 1);
                switch (escaped) {
                    case '"', '\\', '/' -> {
                        result.append(escaped);
                        index++;
                    }
                    case 'b' -> {
                        result.append('\b');
                        index++;
                    }
                    case 'f' -> {
                        result.append('\f');
                        index++;
                    }
                    case 'n' -> {
                        result.append('\n');
                        index++;
                    }
                    case 'r' -> {
                        result.append('\r');
                        index++;
                    }
                    case 't' -> {
                        result.append('\t');
                        index++;
                    }
                    case 'u' -> {
                        if (index + 5 >= source.length()) return result.toString();
                        String hex = source.substring(index + 2, index + 6);
                        try {
                            result.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException error) {
                            return result.toString();
                        }
                        index += 5;
                    }
                    default -> {
                        result.append(escaped);
                        index++;
                    }
                }
            }
            return result.toString();
        }
    }
}
