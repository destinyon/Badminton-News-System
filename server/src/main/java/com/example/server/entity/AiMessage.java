package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("ai_message")
public class AiMessage extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long conversationId;

	private Long userId;

	private String role;

	private String content;

	private String referencesJson;

	private String toolCallsJson;
}
