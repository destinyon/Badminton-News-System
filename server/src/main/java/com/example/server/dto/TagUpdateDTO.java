package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TagUpdateDTO {

	@NotBlank(message = "name cannot be blank")
	private String name;

	@NotNull(message = "sortNo cannot be null")
	private Integer sortNo;

	@NotNull(message = "status cannot be null")
	private Integer status;
}
