package com.example.server.exception;

import java.util.stream.Collectors;

import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.server.common.Result;
import com.example.server.common.ResultCode;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(BusinessException.class)
	public Result<Void> handleBusinessException(BusinessException exception) {
		return Result.failure(exception.getResultCode(), exception.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception) {
		String message = exception.getBindingResult().getFieldErrors().stream()
			.map(error -> error.getField() + " " + error.getDefaultMessage())
			.collect(Collectors.joining(", "));
		return Result.failure(ResultCode.BAD_REQUEST, message);
	}

	@ExceptionHandler(BindException.class)
	public Result<Void> handleBindException(BindException exception) {
		String message = exception.getBindingResult().getFieldErrors().stream()
			.map(error -> error.getField() + " " + error.getDefaultMessage())
			.collect(Collectors.joining(", "));
		return Result.failure(ResultCode.BAD_REQUEST, message);
	}

	@ExceptionHandler(Exception.class)
	public Result<Void> handleException(Exception exception) {
		return Result.failure(ResultCode.SERVER_ERROR, exception.getMessage());
	}
}