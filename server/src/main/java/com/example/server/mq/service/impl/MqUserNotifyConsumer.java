package com.example.server.mq.service.impl;

import java.time.LocalDateTime;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.entity.MqMessage;
import com.example.server.mapper.MqMessageMapper;
import com.example.server.mq.config.MqConfig;
import com.example.server.mq.dto.UserNotifyMessageDTO;
import com.example.server.service.UserNotifyPushService;

@Component
public class MqUserNotifyConsumer {

	private final UserNotifyPushService userNotifyPushService;
	private final MqMessageMapper mqMessageMapper;

	public MqUserNotifyConsumer(UserNotifyPushService userNotifyPushService, MqMessageMapper mqMessageMapper) {
		this.userNotifyPushService = userNotifyPushService;
		this.mqMessageMapper = mqMessageMapper;
	}

	@RabbitListener(queues = MqConfig.NOTIFY_QUEUE)
	@Async
	public void consume(UserNotifyMessageDTO message) {
		if (message == null || message.getMessageKey() == null) {
			return;
		}
		MqMessage mqMessage = mqMessageMapper.selectOne(new LambdaQueryWrapper<MqMessage>()
			.eq(MqMessage::getMessageKey, message.getMessageKey())
			.last("limit 1"));
		if (mqMessage == null) {
			return;
		}
		try {
			userNotifyPushService.push(message);
			mqMessage.setStatus("CONSUMED");
			mqMessage.setConsumedAt(LocalDateTime.now());
			mqMessage.setLastError(null);
			mqMessageMapper.updateById(mqMessage);
		} catch (Exception exception) {
			mqMessage.setStatus("FAILED");
			mqMessage.setRetryCount((mqMessage.getRetryCount() == null ? 0 : mqMessage.getRetryCount()) + 1);
			mqMessage.setNextRetryTime(LocalDateTime.now().plusMinutes(3));
			mqMessage.setLastError(trimError(exception.getMessage()));
			mqMessageMapper.updateById(mqMessage);
		}
	}

	private String trimError(String error) {
		if (error == null) {
			return null;
		}
		return error.length() > 1500 ? error.substring(0, 1500) : error;
	}
}
