package com.example.server.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TrendVO {

	private final String day;
	private final long count;
}