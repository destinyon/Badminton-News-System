package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OperationLogVO {

	private final Long id;
	private final Long adminId;
	private final String moduleName;
	private final String operationType;
	private final String requestUri;
	private final String requestMethod;
	private final String ipAddress;
	private final Integer resultCode;
	private final LocalDateTime createdAt;
}