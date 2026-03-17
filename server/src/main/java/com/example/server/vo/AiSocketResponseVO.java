package com.example.server.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AiSocketResponseVO {

	private final String type;
	private final String message;
	private final AiMessageVO data;
}
