package com.example.server.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FavoriteAddDTO {

	@NotNull(message = "articleId cannot be null")
	private Long articleId;
}