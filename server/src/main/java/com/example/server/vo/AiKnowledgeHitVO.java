package com.example.server.vo;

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
	private final Double score;
}
