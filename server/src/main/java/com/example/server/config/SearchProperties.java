package com.example.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.search")
public class SearchProperties {

	private boolean enableEs = true;

	private String articleIndex = "badminton_articles";

	private boolean keywordFallbackLike = true;
}
