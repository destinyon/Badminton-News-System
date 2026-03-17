package com.example.server.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubmissionUpdateDTO {

	@NotNull(message = "categoryId cannot be null")
	private Long categoryId;

	@NotBlank(message = "title cannot be blank")
	private String title;

	private String summary;

	@Size(max = 500, message = "tags length must be <= 500")
	private String tags;

	@NotBlank(message = "contentText cannot be blank")
	private String contentText;

	private String coverUrl;

	private String videoUrl;

	@Size(max = 9, message = "mediaItems size cannot exceed 9")
	private List<@Valid MediaItemDTO> mediaItems;
}