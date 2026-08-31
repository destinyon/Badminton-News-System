package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("user_profile")
public class UserProfile extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long userId;

	private String nickname;

	@TableField("avatar_url")
	private String avatar;

	@TableField("bio")
	private String intro;

	private String gender;

	private Integer age;

	private Integer playYears;

	private String hometown;
}
