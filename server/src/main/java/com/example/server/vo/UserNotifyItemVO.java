package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserNotifyItemVO {

	private final Long id;

	private final String bizType;

	private final Long receiverUserId;

	private final Long actorUserId;

	private final Long articleId;

	private final Long commentId;

	private final String title;

	private final String content;

	private final Integer readStatus;

	private final LocalDateTime readTime;

	private final LocalDateTime createdAt;
}
