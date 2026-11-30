package com.example.archive.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AssistantChatRequest {
    @NotBlank(message = "问题不能为空")
    @Size(max = 500, message = "问题不能超过500字")
    private String question;

    @Size(max = 200, message = "当前页面路径不能超过200字")
    private String currentRoute;

    @Valid
    @Size(max = 6, message = "历史消息不能超过6条")
    private List<AssistantMessage> history = new ArrayList<>();
}
