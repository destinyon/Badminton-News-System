package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ArticleDetailVO {

	private final Long id;
	private final Long categoryId;
	private final String title;
	private final String summary;
	private final String tags;
	private final Integer coverType;
	private final String coverUrl;
	private final String authorName;
	private final String sourceName;
	private final Integer contentType;
	private final Integer status;
	private final Integer isTop;
	private final Integer isHot;
	private final Long viewCount;
	private final Long favoriteCount;
	private final Long likeCount;
	private final Long shareCount;
	private final Long commentCount;
	private final Boolean liked;
	private final LocalDateTime publishTime;
	private final String contentHtml;
	private final String contentText;
	private final String videoUrl;
	private final String attachmentsJson;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;
}