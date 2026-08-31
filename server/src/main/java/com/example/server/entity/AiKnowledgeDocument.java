package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("ai_knowledge_document")
public class AiKnowledgeDocument extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String title;

	private String sourceType;

	private String sourceUri;

	private String tags;

	private String content;

	private Integer chunkSize;

	private Integer chunkOverlap;

	private String embeddingModel;

	private Integer vectorDimension;

	private Integer status;
}
