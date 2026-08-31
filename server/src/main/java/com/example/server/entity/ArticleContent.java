package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("article_content")
public class ArticleContent {

	@TableId
	private Long articleId;

	private String contentHtml;

	private String contentText;

	private String videoUrl;

	private String attachmentsJson;

	@TableField(value = "create_time", fill = FieldFill.INSERT)
	private LocalDateTime createdAt;

	@TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updatedAt;
}