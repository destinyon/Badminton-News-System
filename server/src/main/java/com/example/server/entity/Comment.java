package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("news_comment")
public class Comment extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long articleId;

	private Long userId;

	private Long parentId;

	private Long rootId;

	private String content;

	private String mediaJson;

	private Long likeCount;

	private Integer status;
}