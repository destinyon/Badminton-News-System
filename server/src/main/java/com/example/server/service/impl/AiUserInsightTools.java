package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.entity.Article;
import com.example.server.entity.ArticleLike;
import com.example.server.entity.Category;
import com.example.server.entity.Comment;
import com.example.server.entity.Favorite;
import com.example.server.mapper.ArticleLikeMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.CategoryMapper;
import com.example.server.mapper.CommentMapper;
import com.example.server.mapper.FavoriteMapper;

class AiUserInsightTools {

	private static final int DEFAULT_LIMIT = 6;
	private static final int MAX_LIMIT = 20;

	private final Long userId;
	private final FavoriteMapper favoriteMapper;
	private final ArticleLikeMapper articleLikeMapper;
	private final CommentMapper commentMapper;
	private final ArticleMapper articleMapper;
	private final CategoryMapper categoryMapper;

	AiUserInsightTools(Long userId,
			FavoriteMapper favoriteMapper,
			ArticleLikeMapper articleLikeMapper,
			CommentMapper commentMapper,
			ArticleMapper articleMapper,
			CategoryMapper categoryMapper) {
		this.userId = userId;
		this.favoriteMapper = favoriteMapper;
		this.articleLikeMapper = articleLikeMapper;
		this.commentMapper = commentMapper;
		this.articleMapper = articleMapper;
		this.categoryMapper = categoryMapper;
	}

	@Tool(description = "查询当前用户最近的点赞、收藏、评论和偏好标签概览。用于回答“我的点赞/收藏/偏好”类问题。")
	public UserInteractionOverview getMyInteractionOverview(
			@ToolParam(description = "最近行为窗口天数，默认30天，取值1-365", required = false) Integer recentDays) {
		Snapshot snapshot = loadSnapshot(Math.max(1, recentDays == null ? 30 : Math.min(recentDays, 365)), DEFAULT_LIMIT);
		return new UserInteractionOverview(
			snapshot.favoriteCount(),
			snapshot.likeCount(),
			snapshot.commentCount(),
			snapshot.topCategories(),
			snapshot.topTags(),
			snapshot.recentArticles(),
			snapshot.generatedAt());
	}

	@Tool(description = "根据关键词检查当前用户在该主题上的偏好和互动强度。用于回答“我是否偏好某主题/某板块”问题。")
	public TopicPreferenceResult getTopicPreference(
			@ToolParam(description = "主题关键词，例如 球员、赛事、装备、教学") String keyword,
			@ToolParam(description = "返回文章数量上限，默认6，最大20", required = false) Integer limit) {
		int safeLimit = safeLimit(limit);
		Snapshot snapshot = loadSnapshot(180, safeLimit);
		String normalized = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : "";
		List<ArticleDigest> matched = snapshot.recentArticles().stream()
			.filter(article -> matchKeyword(article, normalized))
			.limit(safeLimit)
			.toList();
		String level = matched.size() >= 4 ? "high" : (matched.size() >= 2 ? "medium" : "low");
		return new TopicPreferenceResult(keyword, level, matched.size(), matched, snapshot.topCategories(), snapshot.topTags());
	}

	private Snapshot loadSnapshot(int recentDays, int articleLimit) {
		LocalDateTime threshold = LocalDateTime.now().minusDays(recentDays);

		List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
			.eq(Favorite::getUserId, userId)
			.ge(Favorite::getCreatedAt, threshold)
			.orderByDesc(Favorite::getCreatedAt)
			.last("limit " + MAX_LIMIT));

		List<ArticleLike> likes = articleLikeMapper.selectList(new LambdaQueryWrapper<ArticleLike>()
			.eq(ArticleLike::getUserId, userId)
			.ge(ArticleLike::getCreatedAt, threshold)
			.orderByDesc(ArticleLike::getCreatedAt)
			.last("limit " + MAX_LIMIT));

		List<Comment> comments = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
			.eq(Comment::getUserId, userId)
			.eq(Comment::getStatus, 1)
			.ge(Comment::getCreatedAt, threshold)
			.orderByDesc(Comment::getCreatedAt)
			.last("limit " + MAX_LIMIT));

		Set<Long> articleIds = new java.util.LinkedHashSet<>();
		favorites.forEach(item -> articleIds.add(item.getArticleId()));
		likes.forEach(item -> articleIds.add(item.getArticleId()));
		comments.forEach(item -> articleIds.add(item.getArticleId()));

		Map<Long, Article> articleMap = articleIds.isEmpty()
			? Map.of()
			: articleMapper.selectBatchIds(articleIds).stream()
				.collect(Collectors.toMap(Article::getId, article -> article));

		Set<Long> categoryIds = articleMap.values().stream()
			.map(Article::getCategoryId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		Map<Long, String> categoryMap = categoryIds.isEmpty()
			? Map.of()
			: categoryMapper.selectBatchIds(categoryIds).stream()
				.collect(Collectors.toMap(Category::getId, Category::getName));

		Map<Long, InteractionWeight> weightMap = new LinkedHashMap<>();
		favorites.forEach(item -> addWeight(weightMap, item.getArticleId(), 3));
		likes.forEach(item -> addWeight(weightMap, item.getArticleId(), 2));
		comments.forEach(item -> addWeight(weightMap, item.getArticleId(), 1));

		Map<String, Integer> tagCounter = new LinkedHashMap<>();
		Map<String, Integer> categoryCounter = new LinkedHashMap<>();
		for (Map.Entry<Long, InteractionWeight> entry : weightMap.entrySet()) {
			Article article = articleMap.get(entry.getKey());
			if (article == null) {
				continue;
			}
			int weight = entry.getValue().weight;
			String categoryName = categoryMap.get(article.getCategoryId());
			if (StringUtils.hasText(categoryName)) {
				categoryCounter.merge(categoryName.trim(), weight, Integer::sum);
			}
			parseTags(article.getTags()).forEach(tag -> tagCounter.merge(tag, weight, Integer::sum));
		}

		List<ArticleDigest> recentArticles = weightMap.entrySet().stream()
			.sorted((left, right) -> Integer.compare(right.getValue().weight, left.getValue().weight))
			.map(entry -> {
				Article article = articleMap.get(entry.getKey());
				if (article == null) {
					return null;
				}
				return new ArticleDigest(
					article.getId(),
					article.getTitle(),
					categoryMap.get(article.getCategoryId()),
					parseTags(article.getTags()),
					entry.getValue().weight,
					article.getPublishTime());
			})
			.filter(Objects::nonNull)
			.limit(articleLimit)
			.toList();

		return new Snapshot(
			favorites.size(),
			likes.size(),
			comments.size(),
			topItems(categoryCounter),
			topItems(tagCounter),
			recentArticles,
			LocalDateTime.now());
	}

	private int safeLimit(Integer limit) {
		if (limit == null) {
			return DEFAULT_LIMIT;
		}
		return Math.max(1, Math.min(limit, MAX_LIMIT));
	}

	private void addWeight(Map<Long, InteractionWeight> weightMap, Long articleId, int delta) {
		if (articleId == null) {
			return;
		}
		InteractionWeight weight = weightMap.computeIfAbsent(articleId, key -> new InteractionWeight());
		weight.weight += delta;
	}

	private List<String> parseTags(String rawTags) {
		if (!StringUtils.hasText(rawTags)) {
			return List.of();
		}
		String normalized = rawTags.replace("，", ",").replace("|", ",");
		List<String> result = new ArrayList<>();
		for (String part : normalized.split(",")) {
			if (!StringUtils.hasText(part)) {
				continue;
			}
			String tag = part.trim();
			if (!tag.isEmpty()) {
				result.add(tag);
			}
		}
		return result;
	}

	private List<RankedItem> topItems(Map<String, Integer> counter) {
		return counter.entrySet().stream()
			.sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
			.limit(5)
			.map(entry -> new RankedItem(entry.getKey(), entry.getValue()))
			.toList();
	}

	private boolean matchKeyword(ArticleDigest article, String keyword) {
		if (!StringUtils.hasText(keyword)) {
			return true;
		}
		String title = article.title() == null ? "" : article.title().toLowerCase(Locale.ROOT);
		String category = article.categoryName() == null ? "" : article.categoryName().toLowerCase(Locale.ROOT);
		if (title.contains(keyword) || category.contains(keyword)) {
			return true;
		}
		for (String tag : article.tags()) {
			if (tag.toLowerCase(Locale.ROOT).contains(keyword)) {
				return true;
			}
		}
		return false;
	}

	private static class InteractionWeight {
		private int weight;
	}

	private record Snapshot(int favoriteCount,
			int likeCount,
			int commentCount,
			List<RankedItem> topCategories,
			List<RankedItem> topTags,
			List<ArticleDigest> recentArticles,
			LocalDateTime generatedAt) {
	}

	record UserInteractionOverview(int favoriteCount,
			int likeCount,
			int commentCount,
			List<RankedItem> topCategories,
			List<RankedItem> topTags,
			List<ArticleDigest> recentArticles,
			LocalDateTime generatedAt) {
	}

	record TopicPreferenceResult(String keyword,
			String confidenceLevel,
			int matchedArticleCount,
			List<ArticleDigest> matchedArticles,
			List<RankedItem> topCategories,
			List<RankedItem> topTags) {
	}

	record ArticleDigest(Long articleId,
			String title,
			String categoryName,
			List<String> tags,
			int interactionWeight,
			LocalDateTime publishTime) {
	}

	record RankedItem(String name, int score) {
	}
}
