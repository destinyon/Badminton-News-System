package com.example.server.mq.service.impl;

import java.time.LocalDateTime;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.common.RedisKeyConstants;
import com.example.server.entity.Article;
import com.example.server.entity.MqMessage;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.MqMessageMapper;
import com.example.server.mq.config.MqConfig;
import com.example.server.mq.dto.ArticleMetricMessageDTO;

@Component
public class MqArticleMetricConsumer {

	private static final int STATUS_PUBLISHED = 1;
	private static final double HOT_SCORE_HOT_FLAG_BOOST = 100D;
	private static final double HOT_SCORE_VIEW_WEIGHT = 1D;
	private static final double HOT_SCORE_FAVORITE_WEIGHT = 8D;
	private static final double HOT_SCORE_LIKE_WEIGHT = 5D;
	private static final double HOT_SCORE_SHARE_WEIGHT = 10D;

	private final ArticleMapper articleMapper;
	private final MqMessageMapper mqMessageMapper;
	private final StringRedisTemplate stringRedisTemplate;

	public MqArticleMetricConsumer(ArticleMapper articleMapper,
			MqMessageMapper mqMessageMapper,
			StringRedisTemplate stringRedisTemplate) {
		this.articleMapper = articleMapper;
		this.mqMessageMapper = mqMessageMapper;
		this.stringRedisTemplate = stringRedisTemplate;
	}

	@RabbitListener(queues = MqConfig.ARTICLE_METRIC_QUEUE)
	@Async
	public void consume(ArticleMetricMessageDTO message) {
		if (message == null || message.getMessageKey() == null || message.getArticleId() == null) {
			return;
		}
		MqMessage mqMessage = mqMessageMapper.selectOne(new LambdaQueryWrapper<MqMessage>()
			.eq(MqMessage::getMessageKey, message.getMessageKey())
			.last("limit 1"));
		if (mqMessage == null) {
			return;
		}

		try {
			Article article = articleMapper.selectById(message.getArticleId());
			if (article != null) {
				article.setViewCount(increase(article.getViewCount(), message.getViewDelta()));
				article.setFavoriteCount(increase(article.getFavoriteCount(), message.getFavoriteDelta()));
				article.setLikeCount(increase(article.getLikeCount(), message.getLikeDelta()));
				article.setShareCount(increase(article.getShareCount(), message.getShareDelta()));
				articleMapper.updateById(article);
				syncArticleMetricRedis(article);
				clearHotArticleCache();
			}

			mqMessage.setStatus("CONSUMED");
			mqMessage.setConsumedAt(LocalDateTime.now());
			mqMessage.setLastError(null);
			mqMessageMapper.updateById(mqMessage);
		} catch (Exception exception) {
			mqMessage.setStatus("FAILED");
			mqMessage.setRetryCount((mqMessage.getRetryCount() == null ? 0 : mqMessage.getRetryCount()) + 1);
			mqMessage.setNextRetryTime(LocalDateTime.now().plusMinutes(3));
			mqMessage.setLastError(trimError(exception.getMessage()));
			mqMessageMapper.updateById(mqMessage);
		}
	}

	private long increase(Long original, long delta) {
		long current = original == null ? 0L : original;
		return Math.max(0L, current + delta);
	}

	private void syncArticleMetricRedis(Article article) {
		Long articleId = article.getId();
		stringRedisTemplate.opsForValue().set(
			RedisKeyConstants.ARTICLE_VIEW_PREFIX + articleId,
			String.valueOf(article.getViewCount() == null ? 0L : article.getViewCount()));
		stringRedisTemplate.opsForValue().set(
			RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + articleId,
			String.valueOf(article.getFavoriteCount() == null ? 0L : article.getFavoriteCount()));
		stringRedisTemplate.opsForValue().set(
			RedisKeyConstants.ARTICLE_LIKE_PREFIX + articleId,
			String.valueOf(article.getLikeCount() == null ? 0L : article.getLikeCount()));
		stringRedisTemplate.opsForValue().set(
			RedisKeyConstants.ARTICLE_SHARE_PREFIX + articleId,
			String.valueOf(article.getShareCount() == null ? 0L : article.getShareCount()));
		if (article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED) {
			stringRedisTemplate.opsForZSet().add(
				RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET,
				String.valueOf(articleId),
				Math.max(0L, article.getLikeCount() == null ? 0L : article.getLikeCount()));
			stringRedisTemplate.opsForZSet().add(
				RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET,
				String.valueOf(articleId),
				calculateHotScore(article));
		} else {
			stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, String.valueOf(articleId));
			stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(articleId));
		}
	}

	private double calculateHotScore(Article article) {
		double score = (article.getViewCount() == null ? 0L : article.getViewCount()) * HOT_SCORE_VIEW_WEIGHT
			+ (article.getFavoriteCount() == null ? 0L : article.getFavoriteCount()) * HOT_SCORE_FAVORITE_WEIGHT
			+ (article.getLikeCount() == null ? 0L : article.getLikeCount()) * HOT_SCORE_LIKE_WEIGHT
			+ (article.getShareCount() == null ? 0L : article.getShareCount()) * HOT_SCORE_SHARE_WEIGHT;
		if (article.getIsHot() != null && article.getIsHot() == 1) {
			score += HOT_SCORE_HOT_FLAG_BOOST;
		}
		return score;
	}

	private void clearHotArticleCache() {
		java.util.Set<String> keys = stringRedisTemplate.keys(RedisKeyConstants.HOT_ARTICLE_LIST_PREFIX + "*");
		if (keys != null && !keys.isEmpty()) {
			stringRedisTemplate.delete(keys);
		}
	}

	private String trimError(String error) {
		if (error == null) {
			return null;
		}
		return error.length() > 1500 ? error.substring(0, 1500) : error;
	}
}
