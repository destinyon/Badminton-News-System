package com.example.server.controller.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.service.UserNotifyService;
import com.example.server.vo.UserNotifyItemVO;

@RestController
@RequestMapping("/api/app/notifications")
public class AppUserNotifyController {

	private final UserNotifyService userNotifyService;

	public AppUserNotifyController(UserNotifyService userNotifyService) {
		this.userNotifyService = userNotifyService;
	}

	@GetMapping
	public Result<PageResult<UserNotifyItemVO>> pageMine(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "10") Long pageSize) {
		return Result.success(userNotifyService.pageMine(userId, pageNum, pageSize));
	}

	@GetMapping("/unread-count")
	public Result<Long> unreadCount(@RequestHeader("X-User-Id") Long userId) {
		return Result.success(userNotifyService.unreadCount(userId));
	}

	@PutMapping("/{id}/read")
	public Result<Void> markRead(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		userNotifyService.markRead(userId, id);
		return Result.success();
	}

	@PutMapping("/read-all")
	public Result<Void> markAllRead(@RequestHeader("X-User-Id") Long userId) {
		userNotifyService.markAllRead(userId);
		return Result.success();
	}
}
