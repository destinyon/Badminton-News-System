package com.example.server.model;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiKnowledgeVectorHit {

	private Long documentId;
	private Long chunkId;
	private String title;
	private String sourceUri;
	private String chunkContent;
	private String tags;
	private String categoryName;
	private LocalDateTime publishTime;
	private Double score;
}
