package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sys_user")
public class User extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String openid;

	private String nickname;

	private String avatar;

	private String phone;

	private String gender;

	private Integer age;

	private Integer playYears;

	private String hometown;

	private Integer status;

	private LocalDateTime lastLoginTime;
}