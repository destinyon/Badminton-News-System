package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sys_upload_file")
public class UploadFile {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String bizType;

	private String fileName;

	private String fileUrl;

	private String fileType;

	private Long fileSize;

	private Long uploaderId;

	private LocalDateTime createdAt;
}