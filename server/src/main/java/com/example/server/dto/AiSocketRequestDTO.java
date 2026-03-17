package com.example.server.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiSocketRequestDTO {

	private String type;

	private Long conversationId;

	private String content;
}
