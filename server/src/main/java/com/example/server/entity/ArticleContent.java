package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("news_article_content")
public class ArticleContent {

	@TableId
	private Long articleId;

	private String contentHtml;

	private String contentText;

	private String videoUrl;

	private String attachmentsJson;

	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;
}