package com.example.server.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("news_article")
public class Article extends BaseEntity {

	@TableId(type = IdType.AUTO)
	private Long id;

	private Long categoryId;

	private String title;

	private String summary;

	private String tags;

	private Integer coverType;

	private String coverUrl;

	private String authorName;

	private String sourceName;

	private Integer contentType;

	private Integer status;

	private Integer isTop;

	private Integer isHot;

	private Long viewCount;

	private Long favoriteCount;

	private Long likeCount;

	private Long shareCount;

	private Long commentCount;

	private LocalDateTime publishTime;

	private Long createdBy;

	private Long updatedBy;
}