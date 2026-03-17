package com.example.server.exception;

import com.example.server.common.ResultCode;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

	private final ResultCode resultCode;

	public BusinessException(ResultCode resultCode, String message) {
		super(message);
		this.resultCode = resultCode;
	}
}