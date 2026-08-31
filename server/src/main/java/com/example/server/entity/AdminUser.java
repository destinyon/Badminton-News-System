package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("users")
public class AdminUser extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	@TableField("username")
	private String username;

	@TableField("password_hash")
	private String passwordHash;

	@TableField("real_name")
	private String realName;

	@TableField("role")
	private String roleCode;

	private Integer status;

	private LocalDateTime lastLoginTime;
}