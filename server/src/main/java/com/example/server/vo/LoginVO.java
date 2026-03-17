package com.example.server.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoginVO {

	private final String token;
	private final AdminInfoVO adminInfo;
}