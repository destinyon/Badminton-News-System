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
@TableName("user_notify")
public class UserNotify extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String bizType;

	private Long receiverUserId;

	private Long actorUserId;

	private Long articleId;

	private Long commentId;

	private String title;

	private String content;

	private Integer readStatus;

	private LocalDateTime readTime;
}
