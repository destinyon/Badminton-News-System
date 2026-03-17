package com.example.server.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TagStatusDTO {

	@NotNull(message = "status cannot be null")
	private Integer status;
}
