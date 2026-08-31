package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AiKnowledgeHitVO {

	private final Long documentId;
	private final Long chunkId;
	private final String title;
	private final String sourceUri;
	private final String chunkContent;
	private final String tags;
	private final String categoryName;
	private final LocalDateTime publishTime;
	private final Double score;
}
