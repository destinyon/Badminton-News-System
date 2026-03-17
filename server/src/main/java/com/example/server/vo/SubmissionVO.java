package com.example.server.vo;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SubmissionVO {

	private final Long id;
	private final Long categoryId;
	private final String categoryName;
	private final String title;
	private final String summary;
	private final String tags;
	private final String contentText;
	private final String coverUrl;
	private final String videoUrl;
	private final List<MediaItemVO> mediaItems;
	private final Integer status;
	private final String auditRemark;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;
}