package com.example.server.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommentQueryDTO {

	private Long articleId;

	private String sortBy = "latest";

	private Long userId;

	private Integer status;

	private Long pageNum = 1L;

	private Long pageSize = 10L;
}