package com.example.server.service.impl;

import java.util.List;
import java.util.Locale;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.server.config.AiProperties;
import com.example.server.entity.AiMessage;
import com.example.server.service.AiIntentClassifier;
import com.example.server.service.AiIntentResult;
import com.example.server.service.AiIntentType;
import com.example.server.service.AiPromptTemplates;

@Component
public class AiIntentClassifierImpl implements AiIntentClassifier {

	private final AiProperties aiProperties;
	private final ObjectMapper objectMapper;
	private final ChatClient chatClient;

	public AiIntentClassifierImpl(AiProperties aiProperties, ObjectMapper objectMapper, ChatModel chatModel) {
		this.aiProperties = aiProperties;
		this.objectMapper = objectMapper;
		this.chatClient = ChatClient.builder(chatModel).build();
	}

	@Override
	public AiIntentResult classify(String content, List<AiMessage> history) {
		if (!aiProperties.isEnableIntentRouter()) {
			return new AiIntentResult(AiIntentType.RAG_KNOWLEDGE, 0.51D, "intent router disabled", "rag_chain");
		}

		String routePayload = callRouter(buildRouterUserPrompt(content, history));
		RouteDecision decision = parseRouteDecision(routePayload);
		return new AiIntentResult(decision.intentType, decision.confidence, decision.reason, decision.chainName);
	}

	private String callRouter(String userPrompt) {
		try {
			String content = chatClient.prompt()
				.system(AiPromptTemplates.intentRouterPrompt())
				.user(userPrompt)
				.call()
				.content();
			return StringUtils.hasText(content) ? content.trim() : "";
		} catch (Exception exception) {
			return "";
		}
	}

	private String buildRouterUserPrompt(String content, List<AiMessage> history) {
		StringBuilder builder = new StringBuilder();
		builder.append("当前用户输入:\n");
		builder.append(StringUtils.hasText(content) ? content.trim() : "").append("\n\n");
		builder.append("最近用户上下文:\n");
		history.stream()
			.filter(item -> "user".equals(item.getRole()))
			.limit(3)
			.forEach(item -> builder.append("- ").append(item.getContent()).append("\n"));
		return builder.toString();
	}

	private RouteDecision parseRouteDecision(String routePayload) {
		if (!StringUtils.hasText(routePayload)) {
			return new RouteDecision(AiIntentType.RAG_KNOWLEDGE, "rag_chain", 0.50D, "empty router response");
		}

		RouteDecision jsonDecision = parseJsonDecision(routePayload);
		if (jsonDecision != null) {
			return jsonDecision;
		}

		return parseTextDecision(routePayload);
	}

	private RouteDecision parseJsonDecision(String routePayload) {
		try {
			JsonNode root = objectMapper.readTree(routePayload);
			if (!root.isObject()) {
				return null;
			}
			String name = readText(root, "name");
			if (!StringUtils.hasText(name)) {
				name = readText(root, "intent");
			}
			if (!StringUtils.hasText(name)) {
				return null;
			}
			double confidence = root.has("confidence") && root.get("confidence").isNumber()
				? root.get("confidence").asDouble()
				: 0.80D;
			String reason = readText(root, "reason");
			RouteDecision decision = routeDecisionByName(name, confidence, reason);
			return decision != null ? decision : null;
		} catch (Exception exception) {
			return null;
		}
	}

	private RouteDecision parseTextDecision(String routePayload) {
		String normalized = routePayload.trim().toLowerCase(Locale.ROOT);
		RouteDecision decision = routeDecisionByName(normalized, 0.70D, "router plain text response");
		if (decision != null) {
			return decision;
		}
		if (normalized.contains("function_calling")) {
			return new RouteDecision(AiIntentType.FUNCTION_CALLING, "function_calling_chain", 0.70D, "parsed plain text function chain");
		}
		if (normalized.contains("general")) {
			return new RouteDecision(AiIntentType.GENERAL_CHAT, "general_chain", 0.70D, "parsed plain text general chain");
		}
		return new RouteDecision(AiIntentType.RAG_KNOWLEDGE, "rag_chain", 0.55D, "fallback to rag chain");
	}

	private RouteDecision routeDecisionByName(String name, double confidence, String reason) {
		if (!StringUtils.hasText(name)) {
			return null;
		}
		String normalized = name.trim().toLowerCase(Locale.ROOT);
		double safeConfidence = Math.max(0D, Math.min(1D, confidence));
		if ("function_calling_chain".equals(normalized) || "function_calling".equals(normalized)) {
			return new RouteDecision(AiIntentType.FUNCTION_CALLING, "function_calling_chain", safeConfidence, defaultReason(reason));
		}
		if ("general_chain".equals(normalized) || "general_chat".equals(normalized) || "general".equals(normalized)) {
			return new RouteDecision(AiIntentType.GENERAL_CHAT, "general_chain", safeConfidence, defaultReason(reason));
		}
		if ("rag_chain".equals(normalized) || "rag_knowledge".equals(normalized) || "rag".equals(normalized)) {
			return new RouteDecision(AiIntentType.RAG_KNOWLEDGE, "rag_chain", safeConfidence, defaultReason(reason));
		}
		return null;
	}

	private String readText(JsonNode root, String field) {
		return root.has(field) && !root.get(field).isNull() ? root.get(field).asText() : "";
	}

	private String defaultReason(String reason) {
		return StringUtils.hasText(reason) ? reason : "router decision";
	}

	private String latestHistory(List<AiMessage> history) {
		if (history == null || history.isEmpty()) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		history.stream()
			.filter(item -> "user".equals(item.getRole()))
			.limit(2)
			.forEach(item -> builder.append(item.getContent()).append(' '));
		return builder.toString().toLowerCase(Locale.ROOT);
	}

	private static class RouteDecision {

		private final AiIntentType intentType;
		private final String chainName;
		private final double confidence;
		private final String reason;

		private RouteDecision(AiIntentType intentType, String chainName, double confidence, String reason) {
			this.intentType = intentType;
			this.chainName = chainName;
			this.confidence = confidence;
			this.reason = reason;
		}
	}
}
