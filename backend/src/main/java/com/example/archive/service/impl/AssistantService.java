package com.example.archive.service.impl;

import com.example.archive.assistant.AssistantBusinessContextService;
import com.example.archive.assistant.AssistantPromptBuilder;
import com.example.archive.assistant.AssistantUserContext;
import com.example.archive.assistant.DeepSeekAssistantClient;
import com.example.archive.assistant.RagInternalClient;
import com.example.archive.assistant.RagSearchResponse;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.config.RagProperties;
import com.example.archive.dto.request.AssistantChatRequest;
import com.example.archive.dto.request.AssistantMessage;
import com.example.archive.dto.response.AssistantChatResponse;
import com.example.archive.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AssistantService {

    private static final String UNSUPPORTED_ANSWER =
            "当前知识库没有找到足够可靠的依据。请补充具体页面、操作步骤或错误提示，我再帮你判断。";
    private static final Set<String> GREETINGS = Set.of("你好", "您好", "嗨", "哈喽", "hello", "hi");

    private final RagInternalClient ragClient;
    private final DeepSeekAssistantClient deepSeekClient;
    private final AssistantPromptBuilder promptBuilder;
    private final AssistantBusinessContextService businessContextService;
    private final RagProperties ragProperties;
    private final ObjectMapper objectMapper;
    private final TaskExecutor taskExecutor;

    public AssistantChatResponse chat(AssistantChatRequest request) {
        PreparedAnswer prepared = prepare(request, currentUserContext());
        if (prepared.immediate() != null) {
            return prepared.immediate();
        }

        DeepSeekAssistantClient.AiAnswer answer = deepSeekClient
                .answer(prepared.systemPrompt(), prepared.userPrompt())
                .orElse(null);
        if (answer == null) {
            return knowledgeFallback(prepared.hits().get(0));
        }
        return groundedResponse(prepared, answer);
    }

    public SseEmitter streamChat(AssistantChatRequest request) {
        SseEmitter emitter = new SseEmitter(90_000L);
        AssistantUserContext userContext = currentUserContext();
        taskExecutor.execute(() -> {
            try {
                PreparedAnswer prepared = prepare(request, userContext);
                if (prepared.immediate() != null) {
                    streamFixedResponse(emitter, prepared.immediate());
                } else {
                    streamGeneratedResponse(emitter, prepared);
                }
                emitter.complete();
            } catch (Exception error) {
                log.warn("智能客服流式请求失败: {}", error.getClass().getSimpleName());
                try {
                    String message = error instanceof BusinessException
                            ? error.getMessage()
                            : "智能助手暂时不可用，请稍后重试。";
                    sendEvent(emitter, "error", Map.of("message", message));
                } catch (IOException ignored) {
                    log.debug("智能客服流式连接已关闭");
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    private PreparedAnswer prepare(AssistantChatRequest request, AssistantUserContext userContext) {
        String role = userContext.role();
        if (!StringUtils.hasText(role)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "无法识别当前用户角色");
        }

        String question = request.getQuestion().trim();
        String greeting = question.replaceFirst("[\\s!！。?？~～.]+$", "").toLowerCase(java.util.Locale.ROOT);
        if (GREETINGS.contains(greeting)) {
            return PreparedAnswer.immediate(AssistantChatResponse.builder()
                    .answer("你好！我可以帮你查询档案进度、材料要求、调档条件和系统操作。你想了解什么？")
                    .build());
        }
        String currentRoute = normalizeRoute(request.getCurrentRoute());
        String retrievalQuery = expandRetrievalQuery(question, request.getHistory());

        RagSearchResponse ragResponse;
        try {
            ragResponse = ragClient.search(retrievalQuery, role, currentRoute);
        } catch (Exception error) {
            log.warn("智能客服语义检索不可用: {}", error.getClass().getSimpleName());
            return PreparedAnswer.immediate(
                    fallback("语义检索服务暂时不可用，请稍后再试或联系系统管理员。", true)
            );
        }

        List<RagSearchResponse.Hit> hits = ragResponse.getHits();
        if (ragResponse.isInsufficientEvidence() || hits == null || hits.isEmpty()) {
            return PreparedAnswer.immediate(fallback(UNSUPPORTED_ANSWER, false));
        }

        if (!deepSeekClient.isConfigured()) {
            return PreparedAnswer.immediate(knowledgeFallback(hits.get(0)));
        }

        Map<String, Object> businessFacts = businessContextService.currentUserFacts(userContext);
        String systemPrompt = promptBuilder.systemPrompt();
        String userPrompt = promptBuilder.userPrompt(
                question,
                role,
                currentRoute,
                businessFacts,
                hits,
                request.getHistory()
        );
        return new PreparedAnswer(hits, systemPrompt, userPrompt, null);
    }

    private AssistantUserContext currentUserContext() {
        return new AssistantUserContext(
                SecurityUtils.getCurrentRole(),
                SecurityUtils.getCurrentCollege(),
                SecurityUtils.getCurrentStudentId()
        );
    }

    private void streamGeneratedResponse(SseEmitter emitter, PreparedAnswer prepared)
            throws IOException {
        AtomicBoolean emitted = new AtomicBoolean(false);
        AtomicReference<IOException> deliveryError = new AtomicReference<>();

        DeepSeekAssistantClient.AiAnswer answer = deepSeekClient
                .streamAnswer(prepared.systemPrompt(), prepared.userPrompt(), delta -> {
                    if (deliveryError.get() != null) return;
                    try {
                        sendDelta(emitter, delta);
                        emitted.set(true);
                    } catch (IOException error) {
                        deliveryError.set(error);
                    }
                })
                .orElse(null);

        if (deliveryError.get() != null) {
            throw deliveryError.get();
        }

        AssistantChatResponse response;
        if (answer == null) {
            response = knowledgeFallback(prepared.hits().get(0));
            String prefix = emitted.get() ? "\n\n" : "";
            sendDelta(emitter, prefix + response.getAnswer());
        } else {
            response = groundedResponse(prepared, answer);
            if (!emitted.get()) {
                sendDelta(emitter, response.getAnswer());
            }
        }
        sendEvent(emitter, "done", response);
    }

    private void streamFixedResponse(SseEmitter emitter, AssistantChatResponse response)
            throws IOException {
        sendDelta(emitter, response.getAnswer());
        sendEvent(emitter, "done", response);
    }

    private void sendDelta(SseEmitter emitter, String delta) throws IOException {
        sendEvent(emitter, "delta", Map.of("content", delta));
    }

    private void sendEvent(SseEmitter emitter, String name, Object data) throws IOException {
        emitter.send(
                SseEmitter.event()
                        .name(name)
                        .data(objectMapper.writeValueAsString(data), MediaType.APPLICATION_JSON)
        );
    }

    private AssistantChatResponse groundedResponse(
            PreparedAnswer prepared,
            DeepSeekAssistantClient.AiAnswer answer
    ) {
        List<RagSearchResponse.Hit> hits = prepared.hits();
        Map<String, RagSearchResponse.Hit> hitById = hits.stream()
                .collect(Collectors.toMap(
                        RagSearchResponse.Hit::getId,
                        hit -> hit,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        List<AssistantChatResponse.Source> sources = answer.sourceIds().stream()
                .map(hitById::get)
                .filter(hit -> hit != null)
                .map(this::source)
                .toList();

        if (sources.isEmpty() || answer.confidence() < ragProperties.getMinConfidence()) {
            return knowledgeFallback(hits.get(0));
        }

        Set<String> allowedRoutes = hits.stream()
                .map(RagSearchResponse.Hit::getRoute)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        String suggestedRoute = allowedRoutes.contains(answer.suggestedRoute())
                ? answer.suggestedRoute()
                : hits.get(0).getRoute();

        return AssistantChatResponse.builder()
                .answer(answer.answer())
                .steps(answer.steps())
                .sources(sources)
                .confidence(answer.confidence())
                .suggestedRoute(suggestedRoute)
                .needClarification(answer.needClarification())
                .relatedQuestions(answer.relatedQuestions())
                .fallback(false)
                .build();
    }

    private AssistantChatResponse knowledgeFallback(RagSearchResponse.Hit hit) {
        return AssistantChatResponse.builder()
                .answer("智能客服生成服务暂时不可用，先提供知识库中的相关说明：\n" + hit.getContent())
                .steps(List.of())
                .sources(List.of(source(hit)))
                .confidence(Math.min(0.7, Math.max(0, hit.getScore())))
                .suggestedRoute(hit.getRoute())
                .needClarification(false)
                .relatedQuestions(List.of())
                .fallback(true)
                .build();
    }

    private AssistantChatResponse fallback(String answer, boolean clarification) {
        return AssistantChatResponse.builder()
                .answer(answer)
                .steps(List.of())
                .sources(List.of())
                .confidence(0)
                .suggestedRoute("")
                .needClarification(clarification)
                .relatedQuestions(List.of())
                .fallback(true)
                .build();
    }

    private AssistantChatResponse.Source source(RagSearchResponse.Hit hit) {
        return AssistantChatResponse.Source.builder()
                .id(hit.getId())
                .title(hit.getTitle())
                .section(hit.getSection())
                .route(hit.getRoute())
                .build();
    }

    private String expandRetrievalQuery(String question, List<AssistantMessage> history) {
        if (history == null || history.isEmpty()) return question;
        boolean needsContext = question.length() <= 12
                || question.startsWith("那")
                || question.startsWith("这个")
                || question.startsWith("它")
                || question.startsWith("然后")
                || question.startsWith("还有");
        if (!needsContext) return question;

        List<String> previousQuestions = new ArrayList<>();
        for (int index = history.size() - 1; index >= 0; index--) {
            AssistantMessage message = history.get(index);
            if ("user".equals(message.getRole())) {
                previousQuestions.add(0, message.getContent().trim());
                if (previousQuestions.size() >= 2) break;
            }
        }
        if (previousQuestions.isEmpty()) return question;
        previousQuestions.add(question);
        return String.join("。", previousQuestions);
    }

    private String normalizeRoute(String route) {
        if (!StringUtils.hasText(route)) return "";
        String value = route.trim();
        if (value.length() > 200 || !value.startsWith("/") || value.startsWith("//")) return "";
        return value;
    }

    private record PreparedAnswer(
            List<RagSearchResponse.Hit> hits,
            String systemPrompt,
            String userPrompt,
            AssistantChatResponse immediate
    ) {
        private static PreparedAnswer immediate(AssistantChatResponse response) {
            return new PreparedAnswer(List.of(), "", "", response);
        }
    }
}
