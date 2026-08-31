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
public class User extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String username;

	private String passwordHash;

	private String openid;

	private String phone;

	private String email;

	private String role;

	@TableField("real_name")
	private String realName;

	@TableField(exist = false)
	private String nickname;

	@TableField(exist = false)
	private String avatar;

	@TableField(exist = false)
	private String gender;

	@TableField(exist = false)
	private Integer age;

	@TableField(exist = false)
	private Integer playYears;

	@TableField(exist = false)
	private String hometown;

	private Integer status;

	private LocalDateTime lastLoginTime;
}