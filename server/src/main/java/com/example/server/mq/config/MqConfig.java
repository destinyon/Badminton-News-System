package com.example.server.mq.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MqConfig {

	public static final String NOTIFY_EXCHANGE = "bbs.notify.exchange";
	public static final String NOTIFY_QUEUE = "bbs.notify.queue";
	public static final String NOTIFY_ROUTING_KEY = "bbs.notify.user";

	public static final String ARTICLE_METRIC_EXCHANGE = "bbs.article.metric.exchange";
	public static final String ARTICLE_METRIC_QUEUE = "bbs.article.metric.queue";
	public static final String ARTICLE_METRIC_ROUTING_KEY = "bbs.article.metric";

	@Bean
	public DirectExchange notificationExchange() {
		return new DirectExchange(NOTIFY_EXCHANGE, true, false);
	}

	@Bean
	public Queue notificationQueue() {
		return new Queue(NOTIFY_QUEUE, true);
	}

	@Bean
	public Binding notificationBinding(Queue notificationQueue, DirectExchange notificationExchange) {
		return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(NOTIFY_ROUTING_KEY);
	}

	@Bean
	public DirectExchange articleMetricExchange() {
		return new DirectExchange(ARTICLE_METRIC_EXCHANGE, true, false);
	}

	@Bean
	public Queue articleMetricQueue() {
		return new Queue(ARTICLE_METRIC_QUEUE, true);
	}

	@Bean
	public Binding articleMetricBinding(Queue articleMetricQueue, DirectExchange articleMetricExchange) {
		return BindingBuilder.bind(articleMetricQueue).to(articleMetricExchange).with(ARTICLE_METRIC_ROUTING_KEY);
	}

	@Bean
	public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
		return new Jackson2JsonMessageConverter();
	}

	@Bean
	public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
			Jackson2JsonMessageConverter jackson2JsonMessageConverter) {
		RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
		rabbitTemplate.setMessageConverter(jackson2JsonMessageConverter);
		rabbitTemplate.setMandatory(true);
		return rabbitTemplate;
	}
}
