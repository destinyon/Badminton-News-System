package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.ResultCode;
import com.example.server.config.AiProperties;
import com.example.server.entity.AiConversation;
import com.example.server.entity.AiMessage;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.AiConversationMapper;
import com.example.server.mapper.AiMessageMapper;
import com.example.server.mapper.ArticleLikeMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.CategoryMapper;
import com.example.server.mapper.CommentMapper;
import com.example.server.mapper.FavoriteMapper;
import com.example.server.service.AiIntentClassifier;
import com.example.server.service.AiIntentResult;
import com.example.server.service.AiIntentType;
import com.example.server.service.AiPromptTemplates;
import com.example.server.service.AiChatService;
import com.example.server.service.AiKnowledgeService;
import com.example.server.vo.AiConversationVO;
import com.example.server.vo.AiKnowledgeHitVO;
import com.example.server.vo.AiMessageVO;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AiChatServiceImpl implements AiChatService {

	private final AiConversationMapper conversationMapper;
	private final AiMessageMapper messageMapper;
	private final AiKnowledgeService aiKnowledgeService;
	private final FavoriteMapper favoriteMapper;
	private final ArticleLikeMapper articleLikeMapper;
	private final CommentMapper commentMapper;
	private final ArticleMapper articleMapper;
	private final CategoryMapper categoryMapper;
	private final AiProperties aiProperties;
	private final AiIntentClassifier aiIntentClassifier;
	private final ObjectMapper objectMapper;
	private final ChatClient chatClient;
	private final Map<String, ChainSubAgent> subAgents;

	public AiChatServiceImpl(AiConversationMapper conversationMapper,
			AiMessageMapper messageMapper,
			AiKnowledgeService aiKnowledgeService,
			FavoriteMapper favoriteMapper,
			ArticleLikeMapper articleLikeMapper,
			CommentMapper commentMapper,
			ArticleMapper articleMapper,
			CategoryMapper categoryMapper,
			AiProperties aiProperties,
			AiIntentClassifier aiIntentClassifier,
			ObjectMapper objectMapper,
			ChatModel chatModel) {
		this.conversationMapper = conversationMapper;
		this.messageMapper = messageMapper;
		this.aiKnowledgeService = aiKnowledgeService;
		this.favoriteMapper = favoriteMapper;
		this.articleLikeMapper = articleLikeMapper;
		this.commentMapper = commentMapper;
		this.articleMapper = articleMapper;
		this.categoryMapper = categoryMapper;
		this.aiProperties = aiProperties;
		this.aiIntentClassifier = aiIntentClassifier;
		this.objectMapper = objectMapper;
		this.chatClient = ChatClient.builder(chatModel).build();
		this.subAgents = initSubAgents();
	}

	@Override
	@Transactional
	public Long createConversation(Long userId, String title) {
		AiConversation existing = conversationMapper.selectOne(new LambdaQueryWrapper<AiConversation>()
			.eq(AiConversation::getUserId, userId)
			.orderByDesc(AiConversation::getLastActiveAt, AiConversation::getId)
			.last("limit 1"));
		if (existing != null) {
			if (StringUtils.hasText(title) && !title.trim().equals(existing.getTitle())) {
				existing.setTitle(title.trim());
				conversationMapper.updateById(existing);
			}
			return existing.getId();
		}

		AiConversation conversation = new AiConversation();
		conversation.setUserId(userId);
		conversation.setTitle(StringUtils.hasText(title) ? title.trim() : "新会话");
		conversation.setLastMessage(null);
		conversation.setLastActiveAt(LocalDateTime.now());
		conversation.setStatus(1);
		conversationMapper.insert(conversation);
		return conversation.getId();
	}

	@Override
	public PageResult<AiConversationVO> pageConversations(Long userId, Long pageNum, Long pageSize) {
		Page<AiConversation> page = new Page<>(pageNum, pageSize);
		Page<AiConversation> result = conversationMapper.selectPage(page, new LambdaQueryWrapper<AiConversation>()
			.eq(AiConversation::getUserId, userId)
			.orderByDesc(AiConversation::getLastActiveAt, AiConversation::getUpdatedAt));
		List<AiConversationVO> records = result.getRecords().stream().map(this::toConversationVO).toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	public PageResult<AiMessageVO> pageMessages(Long userId, Long conversationId, Long pageNum, Long pageSize) {
		requireConversation(userId, conversationId);
		Page<AiMessage> page = new Page<>(pageNum, pageSize);
		Page<AiMessage> result = messageMapper.selectPage(page, new LambdaQueryWrapper<AiMessage>()
			.eq(AiMessage::getConversationId, conversationId)
			.orderByAsc(AiMessage::getCreatedAt, AiMessage::getId));
		List<AiMessageVO> records = result.getRecords().stream().map(this::toMessageVO).toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	@Transactional
	public AiMessageVO sendMessage(Long userId, Long conversationId, String content) {
		if (!StringUtils.hasText(content)) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "message content cannot be blank");
		}
		AiConversation conversation = requireConversation(userId, conversationId);

		AiMessage userMessage = new AiMessage();
		userMessage.setConversationId(conversationId);
		userMessage.setUserId(userId);
		userMessage.setRole("user");
		userMessage.setMessageType("text");
		userMessage.setContent(content.trim());
		userMessage.setExecuteStatus("success");
		messageMapper.insert(userMessage);

		List<AiMessage> history = messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
			.eq(AiMessage::getConversationId, conversationId)
			.orderByDesc(AiMessage::getCreatedAt, AiMessage::getId)
			.last("limit " + Math.max(6, aiProperties.getChatHistoryLimit())));

		AiIntentResult intentResult = aiIntentClassifier.classify(content, history);
		AiIntentType intentType = intentResult.getIntentType();
		String chainName = StringUtils.hasText(intentResult.getChainName())
			? intentResult.getChainName()
			: routeName(intentType);
		ChainSubAgent subAgent = resolveSubAgent(chainName, intentType);
		String routedChainName = subAgent.getName();
		String retrievalQuery = decideRetrievalQuery(content, history);
		List<AiKnowledgeHitVO> hits = "general_chain".equals(routedChainName)
			? List.of()
			: aiKnowledgeService.retrieveTopK(retrievalQuery, aiProperties.getRagTopK());
		AiUserInsightTools tools = new AiUserInsightTools(
			userId,
			favoriteMapper,
			articleLikeMapper,
			commentMapper,
			articleMapper,
			categoryMapper);

		String answer = subAgent.execute(content, history, hits, tools);
		if (!StringUtils.hasText(answer)) {
			answer = callModel(AiPromptTemplates.generalSystemPrompt(), buildGeneralPrompt(content, history));
		}
		if (!StringUtils.hasText(answer)) {
			answer = buildPlainFallback(content, hits);
		}

		Map<String, Object> toolRecord = new LinkedHashMap<>();
		toolRecord.put("route", routedChainName);
		toolRecord.put("tool", subAgent.getToolType());
		toolRecord.put("intent", intentType.name());
		toolRecord.put("intentConfidence", intentResult.getConfidence());
		toolRecord.put("intentReason", intentResult.getReason());
		toolRecord.put("query", retrievalQuery);
		toolRecord.put("topK", aiProperties.getRagTopK());
		toolRecord.put("hitCount", hits.size());
		toolRecord.put("threshold", aiProperties.getRagScoreThreshold());

		AiMessage assistantMessage = new AiMessage();
		assistantMessage.setConversationId(conversationId);
		assistantMessage.setUserId(userId);
		assistantMessage.setRole("assistant");
		assistantMessage.setMessageType("tool_result");
		assistantMessage.setContent(answer);
		assistantMessage.setReferencesJson(toJson(hits));
		assistantMessage.setToolCallsJson(toJson(toolRecord));
		assistantMessage.setToolName(routedChainName);
		assistantMessage.setToolArgs(toJson(Map.of("query", retrievalQuery)));
		assistantMessage.setToolResult(toJson(Map.of("referenceCount", hits.size())));
		assistantMessage.setModelName("spring-ai-chat");
		assistantMessage.setPromptTokens(Math.max(0, content.length() / 4));
		assistantMessage.setCompletionTokens(Math.max(0, answer.length() / 4));
		assistantMessage.setTotalTokens(assistantMessage.getPromptTokens() + assistantMessage.getCompletionTokens());
		assistantMessage.setExecuteStatus("success");
		messageMapper.insert(assistantMessage);

		if (!StringUtils.hasText(conversation.getTitle()) || "新会话".equals(conversation.getTitle())) {
			conversation.setTitle(buildConversationTitle(content));
		}
		conversation.setLastMessage(answer.length() > 120 ? answer.substring(0, 120) : answer);
		conversation.setLastActiveAt(LocalDateTime.now());
		conversationMapper.updateById(conversation);

		return toMessageVO(assistantMessage);
	}

	private Map<String, ChainSubAgent> initSubAgents() {
		return Map.of(
			"rag_chain",
			new ChainSubAgent(
				"rag_chain",
				"spring.ai.chat",
				(content, history, hits, tools) -> callModel(AiPromptTemplates.ragSystemPrompt(), buildUnifiedPrompt(content, history, hits))),
			"function_calling_chain",
			new ChainSubAgent(
				"function_calling_chain",
				"spring.ai.tools",
				(content, history, hits, tools) -> callModelWithTools(
					AiPromptTemplates.functionCallingSystemPrompt(),
					buildUnifiedPrompt(content, history, hits),
					tools)),
			"general_chain",
			new ChainSubAgent(
				"general_chain",
				"spring.ai.chat",
				(content, history, hits, tools) -> callModel(
					AiPromptTemplates.generalSystemPrompt(),
					buildGeneralPrompt(content, history))));
	}

	private ChainSubAgent resolveSubAgent(String chainName, AiIntentType fallbackIntentType) {
		if (StringUtils.hasText(chainName) && subAgents.containsKey(chainName)) {
			return subAgents.get(chainName);
		}
		String fallbackChain = routeName(fallbackIntentType);
		if (subAgents.containsKey(fallbackChain)) {
			return subAgents.get(fallbackChain);
		}
		return subAgents.get("rag_chain");
	}

	private String routeName(AiIntentType intentType) {
		return switch (intentType) {
			case RAG_KNOWLEDGE -> "rag_chain";
			case FUNCTION_CALLING -> "function_calling_chain";
			case GENERAL_CHAT -> "general_chain";
		};
	}

	private String decideRetrievalQuery(String content, List<AiMessage> history) {
		StringBuilder builder = new StringBuilder(content.trim());
		history.stream()
			.filter(message -> "user".equals(message.getRole()))
			.limit(2)
			.forEach(message -> builder.append(" ").append(message.getContent()));
		String merged = builder.toString();
		return merged.length() > 160 ? merged.substring(0, 160) : merged;
	}

	private String buildUnifiedPrompt(String userInput, List<AiMessage> history, List<AiKnowledgeHitVO> hits) {
		StringBuilder builder = new StringBuilder();
		builder.append("【用户问题】\n").append(userInput).append("\n\n");
		builder.append("【近期对话】\n");
		history.stream()
			.sorted((left, right) -> left.getCreatedAt().compareTo(right.getCreatedAt()))
			.limit(Math.max(6, aiProperties.getChatHistoryLimit()))
			.forEach(message -> builder.append(message.getRole()).append(": ").append(message.getContent()).append("\n"));
		builder.append("\n【论坛知识片段】\n");
		if (hits == null || hits.isEmpty()) {
			builder.append("无命中片段。\n");
		} else {
			for (int index = 0; index < hits.size(); index += 1) {
				AiKnowledgeHitVO hit = hits.get(index);
				builder.append(index + 1)
					.append(". 标题: ").append(hit.getTitle())
					.append(" | 相关度: ").append(String.format("%.3f", hit.getScore()))
					.append(" | 板块: ").append(defaultText(hit.getCategoryName(), "未知"))
					.append(" | 标签: ").append(defaultText(hit.getTags(), "无"))
					.append(" | 发布时间: ").append(hit.getPublishTime() == null ? "未知" : hit.getPublishTime())
					.append("\n")
					.append(hit.getChunkContent())
					.append("\n\n");
			}
		}
		builder.append("\n请你自行判断是否需要调用工具，以及如何融合知识片段与通用能力回答。\n");
		return builder.toString();
	}

	private String buildGeneralPrompt(String userInput, List<AiMessage> history) {
		StringBuilder builder = new StringBuilder();
		builder.append("【用户问题】\n").append(userInput).append("\n\n");
		builder.append("【近期对话】\n");
		history.stream()
			.sorted((left, right) -> left.getCreatedAt().compareTo(right.getCreatedAt()))
			.limit(Math.max(6, aiProperties.getChatHistoryLimit()))
			.forEach(message -> builder.append(message.getRole()).append(": ").append(message.getContent()).append("\n"));
		return builder.toString();
	}

	private String buildPlainFallback(String userInput, List<AiKnowledgeHitVO> hits) {
		if (hits != null && !hits.isEmpty()) {
			return "我先根据论坛知识给你一个简短回答：\n"
				+ hits.stream()
					.limit(3)
					.map(item -> "- " + item.getTitle())
					.reduce((left, right) -> left + "\n" + right)
					.orElse("- 暂无可用结果");
		}
		return "我是羽毛球AI小助手，可以帮你做赛事资讯解读、训练建议、装备方向建议，"
			+ "也能结合你的互动偏好给出个性化参考。你可以继续追问更具体的问题：例如“石宇奇是谁”“双打如何提升前三拍”。";
	}

	private String callModel(String systemPrompt, String userPrompt) {
		try {
			String content = chatClient.prompt()
				.system(systemPrompt)
				.user(userPrompt)
				.call()
				.content();
			return StringUtils.hasText(content) ? content.trim() : "";
		} catch (Exception exception) {
			return "";
		}
	}

	private String callModelWithTools(String systemPrompt, String userPrompt, Object toolObject) {
		try {
			String content = chatClient.prompt()
				.system(systemPrompt)
				.tools(toolObject)
				.user(userPrompt)
				.call()
				.content();
			return StringUtils.hasText(content) ? content.trim() : "";
		} catch (Exception exception) {
			return "";
		}
	}

	private String defaultText(String text, String fallback) {
		return StringUtils.hasText(text) ? text : fallback;
	}

	private AiConversation requireConversation(Long userId, Long conversationId) {
		AiConversation conversation = conversationMapper.selectById(conversationId);
		if (conversation == null || !conversation.getUserId().equals(userId)) {
			throw new BusinessException(ResultCode.NOT_FOUND, "conversation not found");
		}
		return conversation;
	}

	private String buildConversationTitle(String content) {
		String trimmed = content.trim();
		return trimmed.length() > 24 ? trimmed.substring(0, 24) : trimmed;
	}

	private String toJson(Object object) {
		try {
			return objectMapper.writeValueAsString(object);
		} catch (Exception exception) {
			return "{}";
		}
	}

	private AiConversationVO toConversationVO(AiConversation conversation) {
		return AiConversationVO.builder()
			.id(conversation.getId())
			.title(conversation.getTitle())
			.lastMessage(conversation.getLastMessage())
			.lastActiveAt(conversation.getLastActiveAt())
			.createdAt(conversation.getCreatedAt())
			.updatedAt(conversation.getUpdatedAt())
			.build();
	}

	private AiMessageVO toMessageVO(AiMessage message) {
		return AiMessageVO.builder()
			.id(message.getId())
			.conversationId(message.getConversationId())
			.role(message.getRole())
			.content(message.getContent())
			.referencesJson(message.getReferencesJson())
			.toolCallsJson(message.getToolCallsJson())
			.createdAt(message.getCreatedAt())
			.build();
	}

	@FunctionalInterface
	private interface ChainExecutor {

		String execute(String content, List<AiMessage> history, List<AiKnowledgeHitVO> hits, AiUserInsightTools tools);
	}

	private static class ChainSubAgent {

		private final String name;
		private final String toolType;
		private final ChainExecutor executor;

		private ChainSubAgent(String name, String toolType, ChainExecutor executor) {
			this.name = name;
			this.toolType = toolType;
			this.executor = executor;
		}

		private String getName() {
			return name;
		}

		private String getToolType() {
			return toolType;
		}

		private String execute(String content, List<AiMessage> history, List<AiKnowledgeHitVO> hits, AiUserInsightTools tools) {
			return executor.execute(content, history, hits, tools);
		}
	}

}
