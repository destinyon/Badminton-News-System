package com.example.server.config;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.example.server.dto.AiSocketRequestDTO;
import com.example.server.service.AiChatService;
import com.example.server.vo.AiSocketResponseVO;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class AiChatWebSocketHandler extends TextWebSocketHandler {

	private final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();
	private final AiChatService aiChatService;
	private final ObjectMapper objectMapper;

	public AiChatWebSocketHandler(AiChatService aiChatService, ObjectMapper objectMapper) {
		this.aiChatService = aiChatService;
		this.objectMapper = objectMapper;
	}

	@Override
	public void afterConnectionEstablished(WebSocketSession session) throws Exception {
		Long userId = (Long) session.getAttributes().get("userId");
		if (userId == null) {
			session.close(CloseStatus.BAD_DATA);
			return;
		}
		userSessions.put(userId, session);
		session.sendMessage(toMessage(AiSocketResponseVO.builder()
			.type("connected")
			.message("AI助手连接成功")
			.build()));
	}

	@Override
	protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
		Long userId = (Long) session.getAttributes().get("userId");
		if (userId == null) {
			session.sendMessage(toMessage(AiSocketResponseVO.builder().type("error").message("userId missing").build()));
			return;
		}

		AiSocketRequestDTO request = objectMapper.readValue(message.getPayload(), AiSocketRequestDTO.class);
		if ("ping".equalsIgnoreCase(request.getType())) {
			session.sendMessage(toMessage(AiSocketResponseVO.builder().type("pong").message("pong").build()));
			return;
		}

		if (!"chat".equalsIgnoreCase(request.getType())) {
			session.sendMessage(toMessage(AiSocketResponseVO.builder().type("error").message("unsupported type").build()));
			return;
		}

		if (request.getConversationId() == null) {
			session.sendMessage(toMessage(AiSocketResponseVO.builder().type("error").message("conversationId required").build()));
			return;
		}

		try {
			session.sendMessage(toMessage(AiSocketResponseVO.builder().type("processing").message("AI 正在思考...").build()));
			session.sendMessage(toMessage(AiSocketResponseVO.builder()
				.type("assistant")
				.data(aiChatService.sendMessage(userId, request.getConversationId(), request.getContent()))
				.build()));
		} catch (Exception exception) {
			session.sendMessage(toMessage(AiSocketResponseVO.builder().type("error").message(exception.getMessage()).build()));
		}
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
		Long userId = (Long) session.getAttributes().get("userId");
		if (userId != null) {
			userSessions.remove(userId);
		}
		super.afterConnectionClosed(session, status);
	}

	private TextMessage toMessage(AiSocketResponseVO response) throws Exception {
		return new TextMessage(objectMapper.writeValueAsString(response));
	}
}
