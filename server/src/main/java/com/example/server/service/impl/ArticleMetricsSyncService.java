package com.example.server.service.impl;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.common.RedisKeyConstants;
import com.example.server.entity.Article;
import com.example.server.mapper.ArticleMapper;

@Service
public class ArticleMetricsSyncService {

	private static final Logger log = LoggerFactory.getLogger(ArticleMetricsSyncService.class);
	private static final int STATUS_PUBLISHED = 1;
	private static final double HOT_SCORE_HOT_FLAG_BOOST = 100D;
	private static final double HOT_SCORE_VIEW_WEIGHT = 1D;
	private static final double HOT_SCORE_FAVORITE_WEIGHT = 8D;
	private static final double HOT_SCORE_LIKE_WEIGHT = 5D;
	private static final double HOT_SCORE_SHARE_WEIGHT = 10D;

	private final ArticleMapper articleMapper;
	private final StringRedisTemplate stringRedisTemplate;
	private final long syncDelayMs;

	public ArticleMetricsSyncService(ArticleMapper articleMapper,
			StringRedisTemplate stringRedisTemplate,
			@Value("${app.metrics.sync-delay-ms:60000}") long syncDelayMs) {
		this.articleMapper = articleMapper;
		this.stringRedisTemplate = stringRedisTemplate;
		this.syncDelayMs = syncDelayMs;
	}

	@org.springframework.context.annotation.Bean
	public ApplicationRunner articleMetricsWarmupRunner() {
		return (args) -> {
			try {
				warmupRedisMetrics();
			} catch (Exception e) {
				log.warn("Redis warmup skipped: {}. Application will continue without cache.", e.getMessage());
			}
		};
	}

	@Scheduled(fixedDelayString = "${app.metrics.sync-delay-ms:60000}", initialDelayString = "${app.metrics.sync-delay-ms:60000}")
	public void flushRedisMetricsToDatabase() {
		try {
		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>());
		for (Article article : articles) {
			boolean changed = false;

			Long viewCount = getCounter(RedisKeyConstants.ARTICLE_VIEW_PREFIX + article.getId(), article.getViewCount());
			if (!viewCount.equals(nullSafe(article.getViewCount()))) {
				article.setViewCount(viewCount);
				changed = true;
			}

			Long favoriteCount = getCounter(RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + article.getId(), article.getFavoriteCount());
			if (!favoriteCount.equals(nullSafe(article.getFavoriteCount()))) {
				article.setFavoriteCount(favoriteCount);
				changed = true;
			}

			Long likeCount = getCounter(RedisKeyConstants.ARTICLE_LIKE_PREFIX + article.getId(), article.getLikeCount());
			if (!likeCount.equals(nullSafe(article.getLikeCount()))) {
				article.setLikeCount(likeCount);
				changed = true;
			}

			Long shareCount = getCounter(RedisKeyConstants.ARTICLE_SHARE_PREFIX + article.getId(), article.getShareCount());
			if (!shareCount.equals(nullSafe(article.getShareCount()))) {
				article.setShareCount(shareCount);
				changed = true;
			}

			if (changed) {
				articleMapper.updateById(article);
			}
		}
		} catch (Exception e) {
			log.warn("Redis metrics sync skipped: {}", e.getMessage());
		}
	}

	public void warmupRedisMetrics() {
		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>());
		for (Article article : articles) {
			stringRedisTemplate.opsForValue().set(
				RedisKeyConstants.ARTICLE_VIEW_PREFIX + article.getId(),
				String.valueOf(nullSafe(article.getViewCount())));
			stringRedisTemplate.opsForValue().set(
				RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + article.getId(),
				String.valueOf(nullSafe(article.getFavoriteCount())));
			stringRedisTemplate.opsForValue().set(
				RedisKeyConstants.ARTICLE_LIKE_PREFIX + article.getId(),
				String.valueOf(nullSafe(article.getLikeCount())));
			stringRedisTemplate.opsForValue().set(
				RedisKeyConstants.ARTICLE_SHARE_PREFIX + article.getId(),
				String.valueOf(nullSafe(article.getShareCount())));

			if (article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED) {
				stringRedisTemplate.opsForZSet().add(
					RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET,
					String.valueOf(article.getId()),
					nullSafe(article.getLikeCount()));
				stringRedisTemplate.opsForZSet().add(
					RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET,
					String.valueOf(article.getId()),
					calculateHotScore(article));
			} else {
				stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, String.valueOf(article.getId()));
				stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(article.getId()));
			}
		}
	}

	public long getSyncDelayMs() {
		return syncDelayMs;
	}

	private long getCounter(String key, Long fallbackValue) {
		String value = stringRedisTemplate.opsForValue().get(key);
		if (value == null) {
			return nullSafe(fallbackValue);
		}
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException exception) {
			return nullSafe(fallbackValue);
		}
	}

	private long nullSafe(Long value) {
		return value == null ? 0L : value;
	}

	private double calculateHotScore(Article article) {
		double score = nullSafe(article.getViewCount()) * HOT_SCORE_VIEW_WEIGHT
			+ nullSafe(article.getFavoriteCount()) * HOT_SCORE_FAVORITE_WEIGHT
			+ nullSafe(article.getLikeCount()) * HOT_SCORE_LIKE_WEIGHT
			+ nullSafe(article.getShareCount()) * HOT_SCORE_SHARE_WEIGHT;
		if (article.getIsHot() != null && article.getIsHot() == 1) {
			score += HOT_SCORE_HOT_FLAG_BOOST;
		}
		return score;
	}
}