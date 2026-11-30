package com.example.archive.assistant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagSearchRequest {
    private String query;
    private List<String> allowedRoles;
    private String currentRoute;
    private int topK;
}
