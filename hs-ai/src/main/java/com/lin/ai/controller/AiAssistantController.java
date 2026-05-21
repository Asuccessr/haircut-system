package com.lin.ai.controller;

import com.lin.ai.domain.dto.AiChatRequest;
import com.lin.ai.domain.vo.AiMemoryProfileVO;
import com.lin.ai.service.AiChatService;
import com.lin.ai.service.AiMemoryService;
import com.lin.common.utils.ApiResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
@Api(tags = "AI 助手接口")
public class AiAssistantController {

    private final AiChatService chatService;
    private final AiMemoryService memoryService;

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiOperation("流式 AI 对话")
    public SseEmitter chat(@Valid @RequestBody AiChatRequest request) {
        return this.chatService.chat(request);
    }

    @GetMapping("/memory/profile")
    @ApiOperation("获取 AI 记忆画像")
    public ApiResponse<AiMemoryProfileVO> getMemoryProfile() {
        return ApiResponse.success("获取成功", this.memoryService.getMemoryProfile());
    }
}
