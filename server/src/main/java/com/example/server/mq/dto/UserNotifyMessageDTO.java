package com.example.server.mq.dto;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class UserNotifyMessageDTO {

	private String messageKey;

	private String bizType;

	private Long receiverUserId;

	private Long actorUserId;

	private Long articleId;

	private Long commentId;

	private String title;

	private String content;

	private LocalDateTime createdTime;
}
