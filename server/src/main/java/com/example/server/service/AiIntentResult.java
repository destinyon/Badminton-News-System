package com.example.server.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AiIntentResult {

	private final AiIntentType intentType;
	private final double confidence;
	private final String reason;
	private final String chainName;
}
