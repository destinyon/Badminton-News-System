package com.example.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.file")
public class FileStorageProperties {

	private String uploadDir = "uploads";

	private String accessPath = "/uploads/";

	private String storageType = "local";

	private String ossEndpoint;

	private String ossBucket;

	private String ossPublicBaseUrl;

	private String ossAccessKeyId;

	private String ossAccessKeySecret;
}