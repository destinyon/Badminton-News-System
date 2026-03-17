package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BannerVO {

	private final Long id;
	private final String title;
	private final String imageUrl;
	private final String targetType;
	private final String targetValue;
	private final Integer sortNo;
	private final Integer status;
	private final LocalDateTime startTime;
	private final LocalDateTime endTime;
}