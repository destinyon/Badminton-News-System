package com.example.server.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.example.server.config.NotificationWebSocketHandler;
import com.example.server.entity.UserNotify;
import com.example.server.mapper.UserNotifyMapper;
import com.example.server.mq.dto.UserNotifyMessageDTO;
import com.example.server.service.UserNotifyPushService;
import com.example.server.vo.UserNotifyVO;

@Service
public class UserNotifyPushServiceImpl implements UserNotifyPushService {

	private final NotificationWebSocketHandler notificationWebSocketHandler;
	private final UserNotifyMapper userNotifyMapper;

	public UserNotifyPushServiceImpl(NotificationWebSocketHandler notificationWebSocketHandler,
			UserNotifyMapper userNotifyMapper) {
		this.notificationWebSocketHandler = notificationWebSocketHandler;
		this.userNotifyMapper = userNotifyMapper;
	}

	@Override
	public void push(UserNotifyMessageDTO message) {
		if (message == null || message.getReceiverUserId() == null) {
			return;
		}
		LocalDateTime createdTime = message.getCreatedTime() != null ? message.getCreatedTime() : LocalDateTime.now();
		UserNotify userNotify = new UserNotify();
		userNotify.setBizType(message.getBizType());
		userNotify.setReceiverUserId(message.getReceiverUserId());
		userNotify.setActorUserId(message.getActorUserId());
		userNotify.setArticleId(message.getArticleId());
		userNotify.setCommentId(message.getCommentId());
		userNotify.setTitle(message.getTitle());
		userNotify.setContent(message.getContent());
		userNotify.setReadStatus(0);
		userNotifyMapper.insert(userNotify);

		notificationWebSocketHandler.push(message.getReceiverUserId(), UserNotifyVO.builder()
			.id(userNotify.getId())
			.bizType(message.getBizType())
			.receiverUserId(message.getReceiverUserId())
			.actorUserId(message.getActorUserId())
			.articleId(message.getArticleId())
			.commentId(message.getCommentId())
			.title(message.getTitle())
			.content(message.getContent())
			.readStatus(0)
			.readTime(null)
			.createdTime(userNotify.getCreatedAt() != null ? userNotify.getCreatedAt() : createdTime)
			.build());
	}
}
