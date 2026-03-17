package com.example.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("news_tag")
public class Tag extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private String name;

	private Integer sortNo;

	private Integer status;
}
