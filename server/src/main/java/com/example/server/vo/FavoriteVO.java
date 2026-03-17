package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FavoriteVO {

	private final Long articleId;
	private final String title;
	private final String summary;
	private final String tags;
	private final String coverUrl;
	private final String authorName;
	private final LocalDateTime publishTime;
	private final LocalDateTime favoritedAt;
}