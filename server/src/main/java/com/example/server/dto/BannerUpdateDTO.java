package com.example.server.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BannerUpdateDTO {

	@NotBlank(message = "title cannot be blank")
	private String title;

	@NotBlank(message = "imageUrl cannot be blank")
	private String imageUrl;

	@NotBlank(message = "targetType cannot be blank")
	private String targetType;

	private String targetValue;

	@NotNull(message = "sortNo cannot be null")
	private Integer sortNo;

	@NotNull(message = "status cannot be null")
	private Integer status;

	private LocalDateTime startTime;

	private LocalDateTime endTime;
}