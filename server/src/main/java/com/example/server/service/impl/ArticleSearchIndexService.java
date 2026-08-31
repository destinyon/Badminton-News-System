package com.example.server.service.impl;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.server.config.SearchProperties;
import com.example.server.entity.Article;

import co.elastic.clients.elasticsearch.ElasticsearchClient;

@Service
public class ArticleSearchIndexService {

	private final SearchProperties searchProperties;
	private final ElasticsearchClient elasticsearchClient;

	public ArticleSearchIndexService(SearchProperties searchProperties, ElasticsearchClient elasticsearchClient) {
		this.searchProperties = searchProperties;
		this.elasticsearchClient = elasticsearchClient;
	}

	public void upsertArticle(Article article) {
		if (!searchProperties.isEnableEs() || article == null || article.getId() == null) {
			return;
		}
		Map<String, Object> document = new LinkedHashMap<>();
		document.put("id", article.getId());
		document.put("categoryId", article.getCategoryId());
		document.put("title", article.getTitle());
		document.put("summary", article.getSummary());
		document.put("content", article.getContent());
		document.put("tags", article.getTags());
		document.put("authorName", article.getAuthorName());
		document.put("sourceName", article.getSourceName());
		document.put("status", article.getStatus());
		document.put("isTop", article.getIsTop());
		document.put("isHot", article.getIsHot());
		document.put("publishTime", article.getPublishTime() == null ? null : article.getPublishTime().toString());
		try {
			elasticsearchClient.index(request -> request
				.index(searchProperties.getArticleIndex())
				.id(String.valueOf(article.getId()))
				.document(document));
		} catch (Exception ignored) {
			// Keep DB write path available when ES is unavailable.
		}
	}

	public void removeArticle(Long articleId) {
		if (!searchProperties.isEnableEs() || articleId == null) {
			return;
		}
		try {
			elasticsearchClient.delete(request -> request.index(searchProperties.getArticleIndex()).id(String.valueOf(articleId)));
		} catch (Exception ignored) {
			// Keep DB write path available when ES is unavailable.
		}
	}
}
