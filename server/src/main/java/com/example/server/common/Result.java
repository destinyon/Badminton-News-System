package com.example.server.common;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class Result<T> {

	private final int code;
	private final String message;
	private final T data;
	private final LocalDateTime timestamp;

	public static <T> Result<T> success(T data) {
		return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data, LocalDateTime.now());
	}

	public static Result<Void> success() {
		return success(null);
	}

	public static <T> Result<T> failure(ResultCode resultCode, String message) {
		return new Result<>(resultCode.getCode(), message, null, LocalDateTime.now());
	}
}