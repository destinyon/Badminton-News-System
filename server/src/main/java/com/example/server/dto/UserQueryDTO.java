package com.example.server.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserQueryDTO {

	private String keyword;

	private Integer status;

	private Long pageNum = 1L;

	private Long pageSize = 10L;
}
