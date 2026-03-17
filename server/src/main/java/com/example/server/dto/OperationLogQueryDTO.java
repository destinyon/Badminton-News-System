package com.example.server.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OperationLogQueryDTO {

	private String moduleName;

	private String operationType;

	private Long pageNum = 1L;

	private Long pageSize = 10L;
}