package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("ai_knowledge_chunk")
public class AiKnowledgeChunk extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long documentId;

	private Integer chunkIndex;

	private String content;

	private String keywords;

	private String embeddingJson;

	private Integer tokenCount;

	private Integer status;
}
