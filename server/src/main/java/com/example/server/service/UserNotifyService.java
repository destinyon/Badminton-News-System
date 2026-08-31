package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.vo.UserNotifyItemVO;

public interface UserNotifyService {

	PageResult<UserNotifyItemVO> pageMine(Long userId, Long pageNum, Long pageSize);

	long unreadCount(Long userId);

	void markRead(Long userId, Long notifyId);

	void markAllRead(Long userId);
}
