package com.example.server.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiConversationCreateDTO {

	@Size(max = 120, message = "title length must be <= 120")
	private String title;
}
