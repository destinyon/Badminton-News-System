package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AiMessageVO {

	private final Long id;
	private final Long conversationId;
	private final String role;
	private final String content;
	private final String referencesJson;
	private final String toolCallsJson;
	private final LocalDateTime createdAt;
}
