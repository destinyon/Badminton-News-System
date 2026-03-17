package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
	private final AiProperties aiProperties;
	private final ObjectMapper objectMapper;
	private final ChatClient chatClient;
	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

	public AiChatServiceImpl(AiConversationMapper conversationMapper,
			AiMessageMapper messageMapper,
			AiKnowledgeService aiKnowledgeService,
			AiProperties aiProperties,
			ObjectMapper objectMapper,
			ChatModel chatModel) {
		this.conversationMapper = conversationMapper;
		this.messageMapper = messageMapper;
		this.aiKnowledgeService = aiKnowledgeService;
		this.aiProperties = aiProperties;
		this.objectMapper = objectMapper;
		this.chatClient = ChatClient.builder(chatModel).build();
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
		userMessage.setContent(content.trim());
		messageMapper.insert(userMessage);

		List<AiMessage> history = messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
			.eq(AiMessage::getConversationId, conversationId)
			.orderByDesc(AiMessage::getCreatedAt, AiMessage::getId)
			.last("limit " + Math.max(6, aiProperties.getChatHistoryLimit())));

		String retrievalQuery = decideRetrievalQuery(content, history);
		List<AiKnowledgeHitVO> hits = aiKnowledgeService.retrieveTopK(retrievalQuery, aiProperties.getRagTopK());
		List<WebInsight> webInsights = hits.isEmpty() ? searchWebInsights(retrievalQuery) : List.of();
		String referencesJson = toJson(hits);

		Map<String, Object> toolCallRecord = new LinkedHashMap<>();
		toolCallRecord.put("tool", "knowledge.retrieveTopK");
		toolCallRecord.put("query", retrievalQuery);
		toolCallRecord.put("topK", aiProperties.getRagTopK());
		toolCallRecord.put("hitCount", hits.size());
		if (!webInsights.isEmpty()) {
			toolCallRecord.put("webSearch", webInsights.stream().map(WebInsight::title).toList());
		}

		String answer = generateAnswer(content, history, hits, webInsights);

		AiMessage assistantMessage = new AiMessage();
		assistantMessage.setConversationId(conversationId);
		assistantMessage.setUserId(userId);
		assistantMessage.setRole("assistant");
		assistantMessage.setContent(answer);
		assistantMessage.setReferencesJson(referencesJson);
		assistantMessage.setToolCallsJson(toJson(toolCallRecord));
		messageMapper.insert(assistantMessage);

		if (!StringUtils.hasText(conversation.getTitle()) || "新会话".equals(conversation.getTitle())) {
			conversation.setTitle(buildConversationTitle(content));
		}
		conversation.setLastMessage(answer.length() > 120 ? answer.substring(0, 120) : answer);
		conversation.setLastActiveAt(LocalDateTime.now());
		conversationMapper.updateById(conversation);

		return toMessageVO(assistantMessage);
	}

	private String decideRetrievalQuery(String content, List<AiMessage> history) {
		StringBuilder builder = new StringBuilder(content.trim());
		history.stream()
			.filter(message -> "user".equals(message.getRole()))
			.limit(2)
			.forEach(message -> builder.append(" ").append(message.getContent()));
		String merged = builder.toString();
		return merged.length() > 120 ? merged.substring(0, 120) : merged;
	}

	private String generateAnswer(String userInput, List<AiMessage> history, List<AiKnowledgeHitVO> hits,
			List<WebInsight> webInsights) {
		if (hits.isEmpty()) {
			return composeNoKnowledgeAnswer(userInput, history, webInsights);
		}

		String prompt = buildPrompt(userInput, history, hits, webInsights);
		try {
			String content = chatClient.prompt()
				.system("你是羽球在线小程序AI助手。回答要基于但不限于知识库：优先使用知识库，若知识库无命中则可使用外部检索摘要；禁止编造事实。")
				.user(prompt)
				.call()
				.content();
			if (StringUtils.hasText(content)) {
				return content.trim();
			}
		} catch (Exception ignored) {
		}
		return "基于知识库检索到相关内容：\n"
			+ hits.stream().map(item -> "- " + item.getTitle()).distinct().limit(3).reduce((a, b) -> a + "\n" + b).orElse("暂无");
	}

	private String composeNoKnowledgeAnswer(String userInput, List<AiMessage> history, List<WebInsight> webInsights) {
		StringBuilder builder = new StringBuilder();
		builder.append("平台目前没有相关知识库内容，但是我找到：\n");
		if (webInsights.isEmpty()) {
			builder.append("- 暂未检索到可靠外部摘要\n");
		} else {
			builder.append(webInsights.stream()
				.limit(4)
				.map(item -> "- " + item.title() + "：" + item.snippet())
				.reduce((left, right) -> left + "\n" + right)
				.orElse("- 暂无"));
			builder.append("\n");
		}

		String deepseekSupplement = generateDeepseekSupplement(userInput, history);
		if (StringUtils.hasText(deepseekSupplement)) {
			builder.append("\n补充说明（DeepSeek）：\n").append(deepseekSupplement.trim());
		}
		return builder.toString().trim();
	}

	private String generateDeepseekSupplement(String userInput, List<AiMessage> history) {
		StringBuilder promptBuilder = new StringBuilder();
		promptBuilder.append("用户问题：").append(userInput).append("\n");
		promptBuilder.append("请基于你的通识知识给出简要补充说明，限制在220字以内，避免编造具体数据。\n");
		history.stream()
			.filter(message -> "user".equals(message.getRole()))
			.limit(2)
			.forEach(message -> promptBuilder.append("历史问题：").append(message.getContent()).append("\n"));
		try {
			String content = chatClient.prompt()
				.system("你是羽毛球资讯助手，请用中文给出客观、简洁的知识补充。")
				.user(promptBuilder.toString())
				.call()
				.content();
			return StringUtils.hasText(content) ? content.trim() : "";
		} catch (Exception exception) {
			return "";
		}
	}

	private String buildPrompt(String userInput, List<AiMessage> history, List<AiKnowledgeHitVO> hits,
			List<WebInsight> webInsights) {
		StringBuilder builder = new StringBuilder();
		builder.append("【用户问题】\n").append(userInput).append("\n\n");
		builder.append("【近期对话】\n");
		history.stream()
			.sorted((left, right) -> left.getCreatedAt().compareTo(right.getCreatedAt()))
			.forEach(message -> builder.append(message.getRole()).append(": ").append(message.getContent()).append("\n"));
		builder.append("\n【检索到的知识片段】\n");
		if (hits.isEmpty()) {
			builder.append("无\n");
		} else {
			for (int index = 0; index < hits.size(); index += 1) {
				AiKnowledgeHitVO hit = hits.get(index);
				builder.append(index + 1)
					.append(". ")
					.append(hit.getTitle())
					.append(" (score=")
					.append(String.format("%.3f", hit.getScore()))
					.append(")\n")
					.append(hit.getChunkContent())
					.append("\n");
			}
		}
		builder.append("\n【外部检索摘要】\n");
		if (webInsights.isEmpty()) {
			builder.append("无\n");
		} else {
			for (int index = 0; index < webInsights.size(); index += 1) {
				WebInsight insight = webInsights.get(index);
				builder.append(index + 1)
					.append(". ")
					.append(insight.title())
					.append("\n")
					.append(insight.snippet())
					.append("\n");
			}
		}
		builder.append("\n请给出最终回答\n");
		if (hits.isEmpty() && !webInsights.isEmpty()) {
			builder.append("如果知识库无命中，回复必须以“平台目前没有相关知识库内容，但是我找到：”开头。\n");
		}
		return builder.toString();
	}

	private List<WebInsight> searchWebInsights(String query) {
		String cleanQuery = StringUtils.hasText(query) ? query.trim() : "羽毛球资讯";
		List<WebInsight> results = new ArrayList<>();
		results.addAll(searchDuckDuckGo(cleanQuery));
		results.addAll(searchWikipedia(cleanQuery));
		return deduplicateWebInsights(results, 6);
	}

	private List<WebInsight> searchDuckDuckGo(String query) {
		try {
			String url = "https://api.duckduckgo.com/?q="
				+ URLEncoder.encode(query + " 羽毛球", StandardCharsets.UTF_8)
				+ "&format=json&no_html=1&skip_disambig=1";
			HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.GET()
				.build();
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				return List.of();
			}
			Map<String, Object> payload = objectMapper.readValue(response.body(), Map.class);
			String heading = String.valueOf(payload.getOrDefault("Heading", ""));
			String abstractText = String.valueOf(payload.getOrDefault("AbstractText", ""));
			if (!StringUtils.hasText(heading) || !StringUtils.hasText(abstractText)) {
				return List.of();
			}
			return List.of(new WebInsight(heading.trim(), abstractText.trim()));
		} catch (Exception exception) {
			return List.of();
		}
	}

	private List<WebInsight> searchWikipedia(String query) {
		try {
			String keyword = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
			String searchUrl = "https://zh.wikipedia.org/w/api.php?action=query&list=search&srsearch=" + keyword
				+ "&format=json&srlimit=3";
			HttpRequest searchRequest = HttpRequest.newBuilder(URI.create(searchUrl))
				.timeout(Duration.ofSeconds(8))
				.GET()
				.build();
			HttpResponse<String> searchResponse = httpClient.send(searchRequest, HttpResponse.BodyHandlers.ofString());
			if (searchResponse.statusCode() < 200 || searchResponse.statusCode() >= 300) {
				return List.of();
			}
			Map<String, Object> payload = objectMapper.readValue(searchResponse.body(), Map.class);
			Map<String, Object> queryNode = (Map<String, Object>) payload.get("query");
			if (queryNode == null || !(queryNode.get("search") instanceof List<?> searchList)) {
				return List.of();
			}
			List<WebInsight> results = new ArrayList<>();
			for (Object item : searchList) {
				if (!(item instanceof Map<?, ?> map)) {
					continue;
				}
				Object titleObj = map.get("title");
				Object snippetObj = map.get("snippet");
				String title = titleObj == null ? "" : String.valueOf(titleObj);
				String snippet = snippetObj == null ? "" : String.valueOf(snippetObj)
					.replaceAll("<[^>]+>", "")
					.replace("&quot;", "\"")
					.replace("&#39;", "'")
					.trim();
				if (StringUtils.hasText(title) && StringUtils.hasText(snippet)) {
					results.add(new WebInsight(title, snippet));
				}
			}
			return results;
		} catch (Exception exception) {
			return List.of();
		}
	}

	private List<WebInsight> deduplicateWebInsights(List<WebInsight> insights, int limit) {
		Set<String> seen = new HashSet<>();
		List<WebInsight> result = new ArrayList<>();
		for (WebInsight item : insights) {
			if (item == null || !StringUtils.hasText(item.title()) || !StringUtils.hasText(item.snippet())) {
				continue;
			}
			String key = item.title().trim().toLowerCase();
			if (seen.contains(key)) {
				continue;
			}
			seen.add(key);
			result.add(item);
			if (result.size() >= limit) {
				break;
			}
		}
		return result;
	}

	private record WebInsight(String title, String snippet) {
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
}
