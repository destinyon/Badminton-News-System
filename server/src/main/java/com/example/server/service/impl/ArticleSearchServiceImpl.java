package com.example.server.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.example.server.config.SearchProperties;
import com.example.server.model.ArticleSearchResult;
import com.example.server.service.ArticleSearchService;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.SearchResponse;

@Service
public class ArticleSearchServiceImpl implements ArticleSearchService {

	private final SearchProperties searchProperties;
	private final ElasticsearchClient elasticsearchClient;

	public ArticleSearchServiceImpl(SearchProperties searchProperties, ElasticsearchClient elasticsearchClient) {
		this.searchProperties = searchProperties;
		this.elasticsearchClient = elasticsearchClient;
	}

	@Override
	public ArticleSearchResult searchArticleIds(String keyword,
			String tag,
			Long categoryId,
			String authorName,
			Integer status,
			long pageNum,
			long pageSize) {
		if (!searchProperties.isEnableEs() || !StringUtils.hasText(keyword)) {
			return new ArticleSearchResult(0L, List.of());
		}
		if (StringUtils.hasText(tag)) {
			return new ArticleSearchResult(0L, List.of());
		}

		int from = (int) Math.max(0, (pageNum - 1) * pageSize);
		int size = (int) Math.max(1, pageSize);
		try {
			SearchResponse<Map> response = elasticsearchClient.search(request -> request
				.index(searchProperties.getArticleIndex())
				.from(from)
				.size(size)
				.query(query -> query.bool(bool -> {
					bool.must(must -> must.multiMatch(mm -> mm
						.query(keyword)
						.fields("title^4", "summary^3", "tags^2", "authorName^2", "sourceName", "content")
						.minimumShouldMatch("60%")));
					if (status != null) {
						bool.filter(filter -> filter.term(term -> term.field("status").value(status)));
					}
					if (categoryId != null) {
						bool.filter(filter -> filter.term(term -> term.field("categoryId").value(categoryId)));
					}
					if (StringUtils.hasText(authorName)) {
						bool.filter(filter -> filter.match(match -> match.field("authorName").query(authorName)));
					}
					return bool;
				}))
				.sort(sort -> sort.score(score -> score.order(SortOrder.Desc)))
				.sort(sort -> sort.field(field -> field.field("publishTime").order(SortOrder.Desc))),
				Map.class);

			List<Long> ids = new ArrayList<>();
			response.hits().hits().forEach(hit -> {
				if (StringUtils.hasText(hit.id())) {
					ids.add(Long.valueOf(hit.id()));
				}
			});
			long total = response.hits().total() == null ? ids.size() : response.hits().total().value();
			return new ArticleSearchResult(total, ids);
		} catch (Exception exception) {
			return new ArticleSearchResult(0L, List.of());
		}
	}
}
