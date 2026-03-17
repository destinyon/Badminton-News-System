package com.example.server.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CategoryVO {

	private final Long id;
	private final String name;
	private final String code;
	private final Integer sortNo;
	private final Integer status;
}