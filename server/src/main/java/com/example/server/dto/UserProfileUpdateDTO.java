package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserProfileUpdateDTO {

	@NotBlank(message = "nickname cannot be blank")
	@Size(max = 64, message = "nickname length must be <= 64")
	private String nickname;

	@Size(max = 255, message = "avatar length must be <= 255")
	private String avatar;

	@Size(max = 32, message = "phone length must be <= 32")
	private String phone;

	@Size(max = 16, message = "gender length must be <= 16")
	private String gender;

	@PositiveOrZero(message = "age must be >= 0")
	private Integer age;

	@PositiveOrZero(message = "playYears must be >= 0")
	private Integer playYears;

	@Size(max = 64, message = "hometown length must be <= 64")
	private String hometown;
}