package com.example.server.mq.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.entity.MqMessage;
import com.example.server.mapper.MqMessageMapper;
import com.example.server.mq.config.MqConfig;
import com.example.server.mq.dto.ArticleMetricMessageDTO;
import com.example.server.mq.dto.UserNotifyMessageDTO;
import com.example.server.mq.service.MqProducer;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class MqRetryScheduler {

	private final MqMessageMapper mqMessageMapper;
	private final MqProducer mqProducer;
	private final ObjectMapper objectMapper;

	public MqRetryScheduler(MqMessageMapper mqMessageMapper,
			MqProducer mqProducer,
			ObjectMapper objectMapper) {
		this.mqMessageMapper = mqMessageMapper;
		this.mqProducer = mqProducer;
		this.objectMapper = objectMapper;
	}

	@Scheduled(fixedDelay = 30000)
	public void retryFailedMessages() {
		List<MqMessage> failedMessages = mqMessageMapper.selectList(new LambdaQueryWrapper<MqMessage>()
			.in(MqMessage::getStatus, List.of("FAILED", "PENDING"))
			.lt(MqMessage::getRetryCount, 16)
			.and(query -> query.isNull(MqMessage::getNextRetryTime).or().le(MqMessage::getNextRetryTime, LocalDateTime.now()))
			.orderByAsc(MqMessage::getUpdatedAt)
			.last("limit 50"));
		for (MqMessage failedMessage : failedMessages) {
			try {
				if (MqConfig.NOTIFY_EXCHANGE.equals(failedMessage.getExchangeName())) {
					UserNotifyMessageDTO payload = objectMapper.readValue(failedMessage.getPayloadJson(),
						UserNotifyMessageDTO.class);
					payload.setMessageKey(failedMessage.getMessageKey());
					mqProducer.sendNotify(payload);
				} else if (MqConfig.ARTICLE_METRIC_EXCHANGE.equals(failedMessage.getExchangeName())) {
					ArticleMetricMessageDTO payload = objectMapper.readValue(failedMessage.getPayloadJson(),
						ArticleMetricMessageDTO.class);
					payload.setMessageKey(failedMessage.getMessageKey());
					mqProducer.sendArticleMetric(payload);
				}
			} catch (Exception exception) {
				failedMessage.setRetryCount((failedMessage.getRetryCount() == null ? 0 : failedMessage.getRetryCount()) + 1);
				failedMessage.setStatus("FAILED");
				failedMessage.setNextRetryTime(LocalDateTime.now().plusMinutes(3));
				failedMessage.setLastError(trimError(exception.getMessage()));
				mqMessageMapper.updateById(failedMessage);
			}
		}
	}

	private String trimError(String error) {
		if (error == null) {
			return null;
		}
		return error.length() > 1500 ? error.substring(0, 1500) : error;
	}
}
