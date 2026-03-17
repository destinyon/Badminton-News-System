package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ArticleListVO {

	private final Long id;
	private final Long categoryId;
	private final String title;
	private final String summary;
	private final String tags;
	private final String coverUrl;
	private final String authorName;
	private final String sourceName;
	private final Integer status;
	private final Integer isTop;
	private final Integer isHot;
	private final Long viewCount;
	private final Long favoriteCount;
	private final Long likeCount;
	private final Long shareCount;
	private final Long commentCount;
	private final LocalDateTime publishTime;
	private final LocalDateTime updatedAt;
}