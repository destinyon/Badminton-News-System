package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sys_admin_user")
public class AdminUser extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String username;

	private String passwordHash;

	private String realName;

	private String roleCode;

	private Integer status;

	private LocalDateTime lastLoginTime;
}