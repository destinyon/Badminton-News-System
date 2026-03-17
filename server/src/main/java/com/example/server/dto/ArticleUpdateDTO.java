package com.example.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArticleUpdateDTO {

	@NotNull(message = "categoryId cannot be null")
	private Long categoryId;

	@NotBlank(message = "title cannot be blank")
	private String title;

	private String tags;

	@NotNull(message = "coverType cannot be null")
	private Integer coverType;

	private String coverUrl;

	private String authorName;

	private String sourceName;

	@NotNull(message = "contentType cannot be null")
	private Integer contentType;

	@NotNull(message = "status cannot be null")
	private Integer status;

	@NotNull(message = "isTop cannot be null")
	private Integer isTop;

	@NotNull(message = "isHot cannot be null")
	private Integer isHot;

	private String contentHtml;

	private String contentText;

	private String videoUrl;

	private String attachmentsJson;
}