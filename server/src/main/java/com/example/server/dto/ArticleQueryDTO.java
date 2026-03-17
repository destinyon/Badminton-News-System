package com.example.server.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArticleQueryDTO {

	private String keyword;

	private String tag;

	private String authorName;

	private Long categoryId;

	private Integer status;

	private Long pageNum = 1L;

	private Long pageSize = 10L;
}