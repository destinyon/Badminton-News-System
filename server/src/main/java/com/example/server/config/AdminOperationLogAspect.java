package com.example.server.config;

import java.time.LocalDateTime;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.entity.AdminUser;
import com.example.server.entity.OperationLog;
import com.example.server.mapper.AdminUserMapper;
import com.example.server.service.LogService;

import jakarta.servlet.http.HttpServletRequest;

@Aspect
@Component
public class AdminOperationLogAspect {

	private final LogService logService;
	private final AdminUserMapper adminUserMapper;

	public AdminOperationLogAspect(LogService logService, AdminUserMapper adminUserMapper) {
		this.logService = logService;
		this.adminUserMapper = adminUserMapper;
	}

	@Around("execution(* com.example.server.controller.admin..*(..)) && !execution(* com.example.server.controller.admin.AdminLogController.*(..))")
	public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
		LocalDateTime createdAt = LocalDateTime.now();
		Integer resultCode = 200;
		try {
			return joinPoint.proceed();
		} catch (Throwable throwable) {
			resultCode = 500;
			throw throwable;
		} finally {
			ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
			if (attributes != null) {
				HttpServletRequest request = attributes.getRequest();
				OperationLog operationLog = new OperationLog();
				operationLog.setAdminId(resolveAdminId());
				operationLog.setModuleName(joinPoint.getSignature().getDeclaringType().getSimpleName());
				operationLog.setOperationType(joinPoint.getSignature().getName());
				operationLog.setRequestUri(request.getRequestURI());
				operationLog.setRequestMethod(request.getMethod());
				operationLog.setIpAddress(request.getRemoteAddr());
				operationLog.setResultCode(resultCode);
				operationLog.setCreatedAt(createdAt);
				logService.record(operationLog);
			}
		}
	}

	private Long resolveAdminId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getName() == null) {
			return null;
		}
		AdminUser adminUser = adminUserMapper.selectOne(new LambdaQueryWrapper<AdminUser>()
			.eq(AdminUser::getUsername, authentication.getName())
			.last("limit 1"));
		return adminUser != null ? adminUser.getId() : null;
	}
}