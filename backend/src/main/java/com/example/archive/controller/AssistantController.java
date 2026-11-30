package com.example.archive.controller;

import com.example.archive.assistant.DeepSeekAssistantClient;
import com.example.archive.assistant.RagInternalClient;
import com.example.archive.common.Result;
import com.example.archive.dto.request.AssistantChatRequest;
import com.example.archive.dto.response.AssistantChatResponse;
import com.example.archive.service.impl.AssistantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantService assistantService;
    private final RagInternalClient ragClient;
    private final DeepSeekAssistantClient deepSeekClient;

    @PostMapping("/chat")
    public Result<AssistantChatResponse> chat(@Valid @RequestBody AssistantChatRequest request) {
        return Result.ok(assistantService.chat(request));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AssistantChatRequest request) {
        return assistantService.streamChat(request);
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rag", ragClient.health());
        result.put("deepseekConfigured", deepSeekClient.isConfigured());
        result.put("model", deepSeekClient.modelName());
        return Result.ok(result);
    }
}
