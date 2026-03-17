package com.example.server.controller.admin;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.dto.AdminLoginDTO;
import com.example.server.service.AuthService;
import com.example.server.vo.AdminInfoVO;
import com.example.server.vo.LoginVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

	private final AuthService authService;

	public AdminAuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public Result<LoginVO> login(@Valid @RequestBody AdminLoginDTO adminLoginDTO) {
		return Result.success(authService.adminLogin(adminLoginDTO));
	}

	@GetMapping("/info")
	public Result<AdminInfoVO> info() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		String username = authentication.getName();
		return Result.success(authService.getCurrentAdminInfo(username));
	}

	@PostMapping("/logout")
	public Result<Void> logout() {
		return Result.success();
	}
}