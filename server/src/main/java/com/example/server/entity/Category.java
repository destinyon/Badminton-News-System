package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("article_category")
public class Category extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String name;

	private String code;

	private Integer sortNo;

	private Integer status;
}