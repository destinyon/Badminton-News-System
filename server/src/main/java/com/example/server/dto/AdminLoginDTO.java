package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminLoginDTO {

	@NotBlank(message = "username cannot be blank")
	private String username;

	@NotBlank(message = "password cannot be blank")
	private String password;
}