package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.ResultCode;
import com.example.server.entity.UserNotify;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.UserNotifyMapper;
import com.example.server.service.UserNotifyService;
import com.example.server.vo.UserNotifyItemVO;

@Service
public class UserNotifyServiceImpl implements UserNotifyService {

	private final UserNotifyMapper userNotifyMapper;

	public UserNotifyServiceImpl(UserNotifyMapper userNotifyMapper) {
		this.userNotifyMapper = userNotifyMapper;
	}

	@Override
	public PageResult<UserNotifyItemVO> pageMine(Long userId, Long pageNum, Long pageSize) {
		Page<UserNotify> page = new Page<>(pageNum, pageSize);
		Page<UserNotify> result = userNotifyMapper.selectPage(page, new LambdaQueryWrapper<UserNotify>()
			.eq(UserNotify::getReceiverUserId, userId)
			.orderByDesc(UserNotify::getCreatedAt, UserNotify::getId));
		List<UserNotifyItemVO> records = result.getRecords().stream().map(this::toNotifyVO).toList();
		return new PageResult<>(result.getTotal(), pageNum, pageSize, records);
	}

	@Override
	public long unreadCount(Long userId) {
		return userNotifyMapper.selectCount(new LambdaQueryWrapper<UserNotify>()
			.eq(UserNotify::getReceiverUserId, userId)
			.eq(UserNotify::getReadStatus, 0));
	}

	@Override
	@Transactional
	public void markRead(Long userId, Long notifyId) {
		UserNotify notify = requireMineNotify(userId, notifyId);
		if (notify.getReadStatus() != null && notify.getReadStatus() == 1) {
			return;
		}
		notify.setReadStatus(1);
		notify.setReadTime(LocalDateTime.now());
		userNotifyMapper.updateById(notify);
	}

	@Override
	@Transactional
	public void markAllRead(Long userId) {
		List<UserNotify> unreadList = userNotifyMapper.selectList(new LambdaQueryWrapper<UserNotify>()
			.eq(UserNotify::getReceiverUserId, userId)
			.eq(UserNotify::getReadStatus, 0));
		LocalDateTime readAt = LocalDateTime.now();
		unreadList.forEach(item -> {
			item.setReadStatus(1);
			item.setReadTime(readAt);
			userNotifyMapper.updateById(item);
		});
	}

	private UserNotify requireMineNotify(Long userId, Long notifyId) {
		UserNotify notify = userNotifyMapper.selectById(notifyId);
		if (notify == null || notify.getDeleted() != null && notify.getDeleted() == 1) {
			throw new BusinessException(ResultCode.NOT_FOUND, "notification not found");
		}
		if (!notify.getReceiverUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot access other user's notification");
		}
		return notify;
	}

	private UserNotifyItemVO toNotifyVO(UserNotify item) {
		return UserNotifyItemVO.builder()
			.id(item.getId())
			.bizType(item.getBizType())
			.receiverUserId(item.getReceiverUserId())
			.actorUserId(item.getActorUserId())
			.articleId(item.getArticleId())
			.commentId(item.getCommentId())
			.title(item.getTitle())
			.content(item.getContent())
			.readStatus(item.getReadStatus())
			.readTime(item.getReadTime())
			.createdAt(item.getCreatedAt())
			.build();
	}
}
