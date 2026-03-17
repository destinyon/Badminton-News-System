package com.example.server.vo;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserAdminVO {

	private final Long id;

	private final String openid;

	private final String nickname;

	private final String avatar;

	private final String phone;

	private final String gender;

	private final Integer age;

	private final Integer playYears;

	private final String hometown;

	private final Integer status;

	private final LocalDateTime lastLoginTime;

	private final LocalDateTime createdAt;
}
