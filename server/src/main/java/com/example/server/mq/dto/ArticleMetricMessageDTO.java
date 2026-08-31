package com.example.server.mq.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArticleMetricMessageDTO {

	private String messageKey;

	private Long articleId;

	private Long userId;

	private long viewDelta;

	private long favoriteDelta;

	private long likeDelta;

	private long shareDelta;

	private LocalDateTime createdTime;
}
