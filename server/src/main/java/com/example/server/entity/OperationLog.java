package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sys_operation_log")
public class OperationLog {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long adminId;

	private String moduleName;

	private String operationType;

	private String requestUri;

	private String requestMethod;

	private String ipAddress;

	private Integer resultCode;

	@TableField("create_time")
	private LocalDateTime createdAt;
}