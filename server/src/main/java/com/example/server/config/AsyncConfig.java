package com.example.server.config;

import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class AsyncConfig {

	@Value("${spring.task.execution.pool.core-size:10}")
	private int corePoolSize;

	@Value("${spring.task.execution.pool.max-size:20}")
	private int maxPoolSize;

	@Value("${spring.task.execution.pool.queue-capacity:100}")
	private int queueCapacity;

	@Bean(name = "taskExecutor")
	public Executor taskExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(corePoolSize);
		executor.setMaxPoolSize(maxPoolSize);
		executor.setQueueCapacity(queueCapacity);
		executor.setThreadNamePrefix("async-task-");
		executor.initialize();
		return executor;
	}
}
