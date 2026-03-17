package com.example.server.vo;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardOverviewVO {

	private final long articleCount;
	private final long publishedArticleCount;
	private final long commentCount;
	private final long userCount;
	private final long bannerCount;
}