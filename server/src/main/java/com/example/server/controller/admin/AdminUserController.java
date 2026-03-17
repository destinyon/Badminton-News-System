package com.example.server.controller.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.UserQueryDTO;
import com.example.server.service.UserService;
import com.example.server.vo.UserAdminVO;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

	private final UserService userService;

	public AdminUserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public Result<PageResult<UserAdminVO>> page(UserQueryDTO userQueryDTO) {
		return Result.success(userService.pageForAdmin(userQueryDTO));
	}
}
