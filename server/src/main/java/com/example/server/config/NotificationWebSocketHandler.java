package com.example.server.config;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.example.server.vo.UserNotifyVO;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class NotificationWebSocketHandler extends TextWebSocketHandler {

	private final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();
	private final ObjectMapper objectMapper;

	public NotificationWebSocketHandler(ObjectMapper objectMapper) {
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
		session.sendMessage(new TextMessage(objectMapper.writeValueAsString(Map.of(
			"type", "connected",
			"message", "通知连接成功",
			"time", LocalDateTime.now().toString()))));
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
		Long userId = (Long) session.getAttributes().get("userId");
		if (userId != null) {
			userSessions.remove(userId);
		}
		super.afterConnectionClosed(session, status);
	}

	public void push(Long userId, UserNotifyVO payload) {
		if (userId == null || payload == null) {
			return;
		}
		WebSocketSession session = userSessions.get(userId);
		if (session == null || !session.isOpen()) {
			return;
		}
		try {
			session.sendMessage(new TextMessage(objectMapper.writeValueAsString(Map.of(
				"type", "notify",
				"data", payload))));
		} catch (Exception ignored) {
		}
	}
}
