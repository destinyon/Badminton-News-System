package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("news_submission")
public class NewsSubmission extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long categoryId;

	private Long userId;

	private Long articleId;

	private String title;

	private String summary;

	private String tags;

	private String contentText;

	private String coverUrl;

	private String videoUrl;

	private String mediaJson;

	private Integer status;

	private String auditRemark;
}