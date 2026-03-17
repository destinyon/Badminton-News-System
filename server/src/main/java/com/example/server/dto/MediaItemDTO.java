package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MediaItemDTO {

	@NotBlank(message = "type cannot be blank")
	private String type;

	@NotBlank(message = "url cannot be blank")
	private String url;
}