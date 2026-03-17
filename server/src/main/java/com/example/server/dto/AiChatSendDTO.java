package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiChatSendDTO {

	@NotNull(message = "conversationId cannot be null")
	private Long conversationId;

	@NotBlank(message = "content cannot be blank")
	@Size(max = 4000, message = "content length must be <= 4000")
	private String content;
}
