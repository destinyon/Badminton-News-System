package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("ai_conversation")
public class AiConversation extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long userId;

	private String title;

	private String lastMessage;

	private LocalDateTime lastActiveAt;

	private Integer status;
}
