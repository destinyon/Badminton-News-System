package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("upload_file")
public class UploadFile {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String bizType;

	private String fileName;

	private String fileUrl;

	private String fileType;

	private String storageType;

	private Long fileSize;

	private Long uploaderId;

	@TableField(value = "create_time", fill = FieldFill.INSERT)
	private LocalDateTime createdAt;
}