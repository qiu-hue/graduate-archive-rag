package com.example.archive.assistant;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RagSearchResponse {
    private List<Hit> hits = new ArrayList<>();
    private boolean insufficientEvidence;
    private int knowledgeCount;

    @Data
    public static class Hit {
        private String id;
        private String title;
        private String section;
        private String module;
        private String route;
        private String content;
        private double vectorScore;
        private double keywordScore;
        private double score;
    }
}
