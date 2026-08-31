package com.example.server.service;

import java.util.List;

import com.example.server.entity.AiMessage;

public interface AiIntentClassifier {

	AiIntentResult classify(String content, List<AiMessage> history);
}
