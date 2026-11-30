package com.example.archive.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
public class AssistantChatResponse {
    private String answer;
    @Builder.Default
    private List<String> steps = new ArrayList<>();
    @Builder.Default
    private List<Source> sources = new ArrayList<>();
    private double confidence;
    private String suggestedRoute;
    private boolean needClarification;
    @Builder.Default
    private List<String> relatedQuestions = new ArrayList<>();
    private boolean fallback;

    @Data
    @Builder
    public static class Source {
        private String id;
        private String title;
        private String section;
        private String route;
    }
}
