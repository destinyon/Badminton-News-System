package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("mq_message")
public class MqMessage extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String messageKey;

	private String exchangeName;

	private String routingKey;

	private String payloadJson;

	private String headersJson;

	private String status;

	private Integer retryCount;

	private Integer maxRetryCount;

	private java.time.LocalDateTime nextRetryTime;

	private String lastError;

	private java.time.LocalDateTime consumedAt;
}
