package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UploadFileVO {

	private final Long id;
	private final String bizType;
	private final String fileName;
	private final String fileUrl;
	private final String fileType;
	private final Long fileSize;
	private final LocalDateTime createdAt;
}