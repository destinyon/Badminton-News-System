package com.example.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

	private boolean useLocalEmbedding = true;

	private int chatHistoryLimit = 12;

	private int ragTopK = 5;

	private int chunkSize = 500;

	private int chunkOverlap = 80;
}
