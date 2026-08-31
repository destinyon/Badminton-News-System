package com.example.server.service.impl;

import java.time.LocalDateTime;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.common.ResultCode;
import com.example.server.dto.AdminLoginDTO;
import com.example.server.entity.AdminUser;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.AdminUserMapper;
import com.example.server.service.AuthService;
import com.example.server.util.JwtTokenUtil;
import com.example.server.vo.AdminInfoVO;
import com.example.server.vo.LoginVO;

@Service
public class AuthServiceImpl implements AuthService {

	private final AdminUserMapper adminUserMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenUtil jwtTokenUtil;

	public AuthServiceImpl(AdminUserMapper adminUserMapper, PasswordEncoder passwordEncoder, JwtTokenUtil jwtTokenUtil) {
		this.adminUserMapper = adminUserMapper;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenUtil = jwtTokenUtil;
	}

	@Override
	public LoginVO adminLogin(AdminLoginDTO adminLoginDTO) {
		AdminUser adminUser = adminUserMapper.selectOne(new LambdaQueryWrapper<AdminUser>()
			.eq(AdminUser::getUsername, adminLoginDTO.getUsername())
			.in(AdminUser::getRoleCode, "ADMIN", "SUPER_ADMIN")
			.last("limit 1"));
		if (adminUser == null) {
			throw new BusinessException(ResultCode.UNAUTHORIZED, "admin user does not exist");
		}
		if (adminUser.getStatus() == null || adminUser.getStatus() != 1) {
			throw new BusinessException(ResultCode.FORBIDDEN, "admin user is disabled");
		}
		if (!passwordEncoder.matches(adminLoginDTO.getPassword(), adminUser.getPasswordHash())) {
			throw new BusinessException(ResultCode.UNAUTHORIZED, "username or password is incorrect");
		}

		adminUser.setLastLoginTime(LocalDateTime.now());
		adminUserMapper.updateById(adminUser);

		AdminInfoVO adminInfo = buildAdminInfo(adminUser);
		String token = jwtTokenUtil.generateToken(adminUser.getId(), adminUser.getUsername(), adminUser.getRoleCode());
		return LoginVO.builder()
			.token(token)
			.adminInfo(adminInfo)
			.build();
	}

	@Override
	public AdminInfoVO getCurrentAdminInfo(String username) {
		AdminUser adminUser = adminUserMapper.selectOne(new LambdaQueryWrapper<AdminUser>()
			.eq(AdminUser::getUsername, username)
			.in(AdminUser::getRoleCode, "ADMIN", "SUPER_ADMIN")
			.last("limit 1"));
		if (adminUser == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "admin user not found");
		}
		return buildAdminInfo(adminUser);
	}

	private AdminInfoVO buildAdminInfo(AdminUser adminUser) {
		return AdminInfoVO.builder()
			.id(adminUser.getId())
			.username(adminUser.getUsername())
			.realName(adminUser.getRealName())
			.roleCode(adminUser.getRoleCode())
			.build();
	}
}