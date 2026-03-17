package com.example.server.controller.app;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.AiChatSendDTO;
import com.example.server.dto.AiConversationCreateDTO;
import com.example.server.service.AiChatService;
import com.example.server.vo.AiConversationVO;
import com.example.server.vo.AiMessageVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/ai")
public class AppAiController {

	private final AiChatService aiChatService;

	public AppAiController(AiChatService aiChatService) {
		this.aiChatService = aiChatService;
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
}
