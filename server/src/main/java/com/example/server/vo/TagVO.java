package com.example.server.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TagVO {

	private final Long id;
	private final String name;
	private final Integer sortNo;
	private final Integer status;
}
