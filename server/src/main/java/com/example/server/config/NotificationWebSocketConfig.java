package com.example.server.config;

import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import jakarta.servlet.http.HttpServletRequest;

@Configuration
@EnableWebSocket
public class NotificationWebSocketConfig implements WebSocketConfigurer {

	private final WebSocketHandler notificationWebSocketHandler;

	public NotificationWebSocketConfig(NotificationWebSocketHandler notificationWebSocketHandler) {
		this.notificationWebSocketHandler = notificationWebSocketHandler;
	}

	@Override
	public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
		registry.addHandler(notificationWebSocketHandler, "/ws/app/notifications")
			.setAllowedOriginPatterns("*")
			.addInterceptors(userIdHandshakeInterceptor());
	}

	private HandshakeInterceptor userIdHandshakeInterceptor() {
		return new HandshakeInterceptor() {
			@Override
			public boolean beforeHandshake(org.springframework.http.server.ServerHttpRequest request,
					org.springframework.http.server.ServerHttpResponse response,
					WebSocketHandler wsHandler,
					Map<String, Object> attributes) {
				String userIdText = null;
				List<String> userIdHeaders = request.getHeaders().get("X-User-Id");
				if (userIdHeaders != null && !userIdHeaders.isEmpty()) {
					userIdText = userIdHeaders.get(0);
				}
				if (userIdText == null && request instanceof org.springframework.http.server.ServletServerHttpRequest servletRequest) {
					HttpServletRequest raw = servletRequest.getServletRequest();
					userIdText = raw.getParameter("userId");
					if (userIdText == null) {
						String auth = raw.getHeader(HttpHeaders.AUTHORIZATION);
						if (auth != null && auth.startsWith("UserId ")) {
							userIdText = auth.substring("UserId ".length());
						}
					}
				}
				if (userIdText == null || userIdText.trim().isEmpty()) {
					return false;
				}
				try {
					attributes.put("userId", Long.valueOf(userIdText.trim()));
					return true;
				} catch (NumberFormatException exception) {
					return false;
				}
			}

			@Override
			public void afterHandshake(org.springframework.http.server.ServerHttpRequest request,
					org.springframework.http.server.ServerHttpResponse response,
					WebSocketHandler wsHandler,
					Exception exception) {
			}
		};
	}
}
