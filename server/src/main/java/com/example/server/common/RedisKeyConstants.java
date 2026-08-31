package com.example.server.common;

public final class RedisKeyConstants {

	public static final String CATEGORY_LIST = "category:list";
	public static final String HOME_BANNER = "banner:home";
	public static final String HOT_ARTICLE_LIST_PREFIX = "article:hot:list:";
	public static final String ARTICLE_HOT_SCORE_ZSET = "article:hot:score";
	public static final String ARTICLE_LIKE_RANK_ZSET = "article:like:rank";
	public static final String ARTICLE_VIEW_PREFIX = "article:view:";
	public static final String ARTICLE_FAVORITE_PREFIX = "article:favorite:";
	public static final String ARTICLE_LIKE_PREFIX = "article:like:";
	public static final String ARTICLE_SHARE_PREFIX = "article:share:";
	public static final String ARTICLE_LIKE_USER_SET_PREFIX = "article:like:users:";

	private RedisKeyConstants() {
	}
}