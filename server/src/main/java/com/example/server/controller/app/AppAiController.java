package com.example.server.controller.app;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.AiChatSendDTO;
import com.example.server.dto.AiConversationCreateDTO;
import com.example.server.service.AiChatService;
import com.example.server.vo.AiConversationVO;
import com.example.server.vo.AiMessageVO;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/ai")
public class AppAiController {

	private final AiChatService aiChatService;
	private final ObjectMapper objectMapper;

	public AppAiController(AiChatService aiChatService, ObjectMapper objectMapper) {
		this.aiChatService = aiChatService;
		this.objectMapper = objectMapper;
	}

	@PostMapping("/conversations")
	public Result<Long> createConversation(@RequestHeader("X-User-Id") Long userId,
			@RequestBody(required = false) AiConversationCreateDTO dto) {
		String title = dto == null ? null : dto.getTitle();
		return Result.success(aiChatService.createConversation(userId, title));
	}

	@GetMapping("/conversations")
	public Result<PageResult<AiConversationVO>> pageConversations(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "20") Long pageSize) {
		return Result.success(aiChatService.pageConversations(userId, pageNum, pageSize));
	}

	@GetMapping("/conversations/{conversationId}/messages")
	public Result<PageResult<AiMessageVO>> pageMessages(@RequestHeader("X-User-Id") Long userId,
			@PathVariable Long conversationId,
			@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "100") Long pageSize) {
		return Result.success(aiChatService.pageMessages(userId, conversationId, pageNum, pageSize));
	}

	@PostMapping("/chat")
	public Result<AiMessageVO> chat(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody AiChatSendDTO dto) {
		return Result.success(aiChatService.sendMessage(userId, dto.getConversationId(), dto.getContent()));
	}

	@PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter chatStream(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody AiChatSendDTO dto) {
		SseEmitter emitter = new SseEmitter(120_000L);
		CompletableFuture.runAsync(() -> streamChat(userId, dto, emitter));
		return emitter;
	}

	private void streamChat(Long userId, AiChatSendDTO dto, SseEmitter emitter) {
		try {
			sendEvent(emitter, "processing", Map.of("type", "processing", "message", "AI 正在思考..."));
			AiMessageVO message = aiChatService.sendMessage(userId, dto.getConversationId(), dto.getContent());
			String fullText = message.getContent() == null ? "" : message.getContent();
			for (int cursor = 0; cursor < fullText.length(); cursor += 24) {
				String delta = fullText.substring(cursor, Math.min(cursor + 24, fullText.length()));
				Map<String, Object> payload = new LinkedHashMap<>();
				payload.put("type", "delta");
				payload.put("delta", delta);
				sendEvent(emitter, "delta", payload);
				Thread.sleep(12L);
			}
			Map<String, Object> payload = new LinkedHashMap<>();
			payload.put("type", "assistant");
			payload.put("data", message);
			sendEvent(emitter, "assistant", payload);
			emitter.complete();
		} catch (Exception exception) {
			try {
				sendEvent(emitter, "error", Map.of("type", "error", "message", safeMessage(exception)));
			} catch (IOException ignored) {
			}
			emitter.complete();
		}
	}

	private void sendEvent(SseEmitter emitter, String event, Object payload) throws IOException {
		emitter.send(SseEmitter.event()
			.name(event)
			.data(objectMapper.writeValueAsString(payload), MediaType.APPLICATION_JSON));
	}

	private String safeMessage(Exception exception) {
		String message = exception.getMessage();
		return message == null || message.isBlank() ? "AI 请求失败" : message;
	}
}
