package com.example.server.common;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PageResult<T> {

	private final long total;
	private final long pageNum;
	private final long pageSize;
	private final List<T> records;
}