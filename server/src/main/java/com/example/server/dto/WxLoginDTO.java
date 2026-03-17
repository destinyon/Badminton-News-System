package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WxLoginDTO {

	@NotBlank(message = "openid cannot be blank")
	private String openid;

	@NotBlank(message = "nickname cannot be blank")
	private String nickname;

	private String avatar;
}