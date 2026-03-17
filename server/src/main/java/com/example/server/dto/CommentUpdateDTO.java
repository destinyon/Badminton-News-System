package com.example.server.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommentUpdateDTO {

	@NotBlank(message = "content cannot be blank")
	private String content;

	@Size(max = 9, message = "mediaItems size cannot exceed 9")
	private List<@Valid MediaItemDTO> mediaItems;
}