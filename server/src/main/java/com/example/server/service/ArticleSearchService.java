package com.example.server.service;

import com.example.server.model.ArticleSearchResult;

public interface ArticleSearchService {

	ArticleSearchResult searchArticleIds(String keyword,
			String tag,
			Long categoryId,
			String authorName,
			Integer status,
			long pageNum,
			long pageSize);
}
