package com.example.server.controller.app;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.dto.WxLoginDTO;
import com.example.server.service.UserService;
import com.example.server.vo.UserProfileVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/auth")
public class AppAuthController {

	private final UserService userService;

	public AppAuthController(UserService userService) {
		this.userService = userService;
	}

	@PostMapping("/wx-login")
	public Result<UserProfileVO> wxLogin(@Valid @RequestBody WxLoginDTO wxLoginDTO) {
		return Result.success(userService.loginOrRegister(wxLoginDTO));
	}

	@GetMapping("/me")
	public Result<UserProfileVO> me(@RequestHeader("X-User-Id") Long userId) {
		return Result.success(userService.getProfile(userId));
	}
}