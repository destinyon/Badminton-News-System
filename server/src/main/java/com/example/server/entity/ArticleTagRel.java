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
@TableName("article_tag_rel")
public class ArticleTagRel {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long articleId;

	private Long tagId;

	@TableField(value = "create_time", fill = FieldFill.INSERT)
	private LocalDateTime createdAt;
}
