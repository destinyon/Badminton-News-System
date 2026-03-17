package com.example.server.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AdminInfoVO {

	private final Long id;
	private final String username;
	private final String realName;
	private final String roleCode;
}