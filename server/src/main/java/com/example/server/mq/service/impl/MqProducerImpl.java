package com.example.server.mq.service.impl;

import java.time.LocalDateTime;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.entity.MqMessage;
import com.example.server.mapper.MqMessageMapper;
import com.example.server.mq.config.MqConfig;
import com.example.server.mq.dto.ArticleMetricMessageDTO;
import com.example.server.mq.dto.UserNotifyMessageDTO;
import com.example.server.mq.service.MqProducer;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class MqProducerImpl implements MqProducer {

	private final RabbitTemplate rabbitTemplate;
	private final MqMessageMapper mqMessageMapper;
	private final ObjectMapper objectMapper;

	public MqProducerImpl(RabbitTemplate rabbitTemplate,
			MqMessageMapper mqMessageMapper,
			ObjectMapper objectMapper) {
		this.rabbitTemplate = rabbitTemplate;
		this.mqMessageMapper = mqMessageMapper;
		this.objectMapper = objectMapper;
	}

	@Override
	@Transactional
	public void sendNotify(UserNotifyMessageDTO message) {
		if (message == null || message.getReceiverUserId() == null) {
			return;
		}
		if (message.getCreatedTime() == null) {
			message.setCreatedTime(LocalDateTime.now());
		}
		if (message.getMessageKey() == null || message.getMessageKey().isBlank()) {
			message.setMessageKey(buildNotifyKey(message));
		}

		MqMessage mqMessage = persistMessage(message.getMessageKey(),
			MqConfig.NOTIFY_EXCHANGE,
			MqConfig.NOTIFY_ROUTING_KEY,
			message);

		try {
			rabbitTemplate.convertAndSend(MqConfig.NOTIFY_EXCHANGE, MqConfig.NOTIFY_ROUTING_KEY, message);
			mqMessage.setStatus("SENT");
			mqMessage.setLastError(null);
			mqMessageMapper.updateById(mqMessage);
		} catch (Exception exception) {
			mqMessage.setStatus("FAILED");
			mqMessage.setRetryCount((mqMessage.getRetryCount() == null ? 0 : mqMessage.getRetryCount()) + 1);
			mqMessage.setLastError(trimError(exception.getMessage()));
			mqMessage.setNextRetryTime(LocalDateTime.now().plusMinutes(3));
			mqMessageMapper.updateById(mqMessage);
		}
	}

	@Override
	@Transactional
	public void sendArticleMetric(ArticleMetricMessageDTO message) {
		if (message == null || message.getArticleId() == null) {
			return;
		}
		if (message.getCreatedTime() == null) {
			message.setCreatedTime(LocalDateTime.now());
		}
		if (message.getMessageKey() == null || message.getMessageKey().isBlank()) {
			message.setMessageKey(buildMetricKey(message));
		}

		MqMessage mqMessage = persistMessage(message.getMessageKey(),
			MqConfig.ARTICLE_METRIC_EXCHANGE,
			MqConfig.ARTICLE_METRIC_ROUTING_KEY,
			message);

		try {
			rabbitTemplate.convertAndSend(MqConfig.ARTICLE_METRIC_EXCHANGE,
				MqConfig.ARTICLE_METRIC_ROUTING_KEY,
				message);
			mqMessage.setStatus("SENT");
			mqMessage.setLastError(null);
			mqMessageMapper.updateById(mqMessage);
		} catch (Exception exception) {
			mqMessage.setStatus("FAILED");
			mqMessage.setRetryCount((mqMessage.getRetryCount() == null ? 0 : mqMessage.getRetryCount()) + 1);
			mqMessage.setLastError(trimError(exception.getMessage()));
			mqMessage.setNextRetryTime(LocalDateTime.now().plusMinutes(3));
			mqMessageMapper.updateById(mqMessage);
		}
	}

	private MqMessage persistMessage(String messageKey, String exchange, String routingKey, Object payload) {
		MqMessage mqMessage = mqMessageMapper.selectOne(new LambdaQueryWrapper<MqMessage>()
			.eq(MqMessage::getMessageKey, messageKey)
			.last("limit 1"));
		if (mqMessage == null) {
			mqMessage = new MqMessage();
			mqMessage.setMessageKey(messageKey);
			mqMessage.setExchangeName(exchange);
			mqMessage.setRoutingKey(routingKey);
			mqMessage.setPayloadJson(toJson(payload));
			mqMessage.setStatus("PENDING");
			mqMessage.setRetryCount(0);
			mqMessage.setMaxRetryCount(16);
			mqMessageMapper.insert(mqMessage);
		}
		return mqMessage;
	}

	private String toJson(Object object) {
		try {
			return objectMapper.writeValueAsString(object);
		} catch (Exception exception) {
			return "{}";
		}
	}

	private String trimError(String error) {
		if (error == null) {
			return null;
		}
		return error.length() > 1500 ? error.substring(0, 1500) : error;
	}

	private String buildNotifyKey(UserNotifyMessageDTO message) {
		String bizType = message.getBizType() == null ? "notify" : message.getBizType();
		String receiver = String.valueOf(message.getReceiverUserId());
		String millis = String.valueOf(System.currentTimeMillis());
		String suffix = message.getCommentId() != null ? String.valueOf(message.getCommentId())
			: (message.getArticleId() != null ? String.valueOf(message.getArticleId()) : "0");
		return bizType + ":" + receiver + ":" + suffix + ":" + millis;
	}

	private String buildMetricKey(ArticleMetricMessageDTO message) {
		String userId = message.getUserId() == null ? "0" : String.valueOf(message.getUserId());
		String millis = String.valueOf(System.currentTimeMillis());
		return "article_metric:" + message.getArticleId() + ":" + userId + ":" + millis;
	}
}
