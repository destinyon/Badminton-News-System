package com.example.server.controller.admin;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.service.AiKnowledgeService;

@RestController
@RequestMapping("/api/admin/ai/knowledge")
public class AdminAiKnowledgeController {

	private final AiKnowledgeService aiKnowledgeService;

	public AdminAiKnowledgeController(AiKnowledgeService aiKnowledgeService) {
		this.aiKnowledgeService = aiKnowledgeService;
	}

	@PostMapping("/rebuild")
	public Result<Void> rebuild() {
		aiKnowledgeService.rebuildFromPublishedArticles();
		return Result.success();
	}
}
