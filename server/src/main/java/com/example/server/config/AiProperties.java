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

	private int ragTopK = 10;

	private double ragScoreThreshold = 0.75D;

	private int chunkSize = 100;

	private int chunkOverlap = 20;

	private int vectorDimension = 1536;

	private boolean enablePgvector = true;

	private boolean enableIntentRouter = true;
}
