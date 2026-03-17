package com.example.server.controller.app;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.dto.UserProfileUpdateDTO;
import com.example.server.service.UserService;
import com.example.server.vo.UserProfileVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/user")
public class AppUserController {

	private final UserService userService;

	public AppUserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping("/profile")
	public Result<UserProfileVO> profile(@RequestHeader("X-User-Id") Long userId) {
		return Result.success(userService.getProfile(userId));
	}

	@PutMapping("/profile")
	public Result<Void> updateProfile(@RequestHeader("X-User-Id") Long userId,
			@Valid @RequestBody UserProfileUpdateDTO userProfileUpdateDTO) {
		userService.updateProfile(userId, userProfileUpdateDTO);
		return Result.success();
	}
}