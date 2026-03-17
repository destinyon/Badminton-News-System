package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AiConversationVO {

	private final Long id;
	private final String title;
	private final String lastMessage;
	private final LocalDateTime lastActiveAt;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;
}
