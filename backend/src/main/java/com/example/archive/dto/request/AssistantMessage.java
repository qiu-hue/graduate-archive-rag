package com.example.archive.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AssistantMessage {
    @NotBlank(message = "历史消息角色不能为空")
    @Pattern(regexp = "user|assistant", message = "历史消息角色只能为 user 或 assistant")
    private String role;

    @NotBlank(message = "历史消息内容不能为空")
    @Size(max = 1200, message = "单条历史消息不能超过1200字")
    private String content;
}
