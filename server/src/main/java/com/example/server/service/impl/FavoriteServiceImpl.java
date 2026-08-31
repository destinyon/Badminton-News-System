package com.example.server.service.impl;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.RedisKeyConstants;
import com.example.server.common.ResultCode;
import com.example.server.entity.Article;
import com.example.server.entity.Favorite;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.FavoriteMapper;
import com.example.server.service.FavoriteService;
import com.example.server.mq.dto.ArticleMetricMessageDTO;
import com.example.server.mq.service.MqProducer;
import com.example.server.vo.FavoriteVO;

@Service
public class FavoriteServiceImpl implements FavoriteService {

	private final FavoriteMapper favoriteMapper;
	private final ArticleMapper articleMapper;
	private final StringRedisTemplate stringRedisTemplate;
	private final MqProducer mqProducer;

	public FavoriteServiceImpl(FavoriteMapper favoriteMapper,
			ArticleMapper articleMapper,
			StringRedisTemplate stringRedisTemplate,
			MqProducer mqProducer) {
		this.favoriteMapper = favoriteMapper;
		this.articleMapper = articleMapper;
		this.stringRedisTemplate = stringRedisTemplate;
		this.mqProducer = mqProducer;
	}

	@Override
	@Transactional
	public void create(Long userId, Long articleId) {
		requireArticle(articleId);
		Favorite existing = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
			.eq(Favorite::getUserId, userId)
			.eq(Favorite::getArticleId, articleId)
			.last("limit 1"));
		if (existing != null) {
			return;
		}
		Favorite favorite = new Favorite();
		favorite.setUserId(userId);
		favorite.setArticleId(articleId);
		favoriteMapper.insert(favorite);
		Article article = requireArticle(articleId);
		initializeFavoriteCounter(articleId, article.getFavoriteCount());
		stringRedisTemplate.opsForValue().increment(RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + articleId);
		ensureHotScoreInitialized(article);
		stringRedisTemplate.opsForZSet().incrementScore(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(articleId), 8D);
		sendMetricEvent(articleId, userId, 1L);
	}

	@Override
	@Transactional
	public void delete(Long userId, Long articleId) {
		Favorite favorite = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
			.eq(Favorite::getUserId, userId)
			.eq(Favorite::getArticleId, articleId)
			.last("limit 1"));
		if (favorite == null) {
			return;
		}
		favoriteMapper.deleteById(favorite.getId());
		Article article = requireArticle(articleId);
		initializeFavoriteCounter(articleId, article.getFavoriteCount());
		decrementFavoriteCounter(articleId);
		ensureHotScoreInitialized(article);
		stringRedisTemplate.opsForZSet().incrementScore(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(articleId), -8D);
		sendMetricEvent(articleId, userId, -1L);
	}

	@Override
	public boolean isFavorited(Long userId, Long articleId) {
		return favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
			.eq(Favorite::getUserId, userId)
			.eq(Favorite::getArticleId, articleId)) > 0;
	}

	@Override
	public PageResult<FavoriteVO> pageMine(Long userId, Long pageNum, Long pageSize) {
		Page<Favorite> page = new Page<>(pageNum, pageSize);
		Page<Favorite> result = favoriteMapper.selectPage(page, new LambdaQueryWrapper<Favorite>()
			.eq(Favorite::getUserId, userId)
			.orderByDesc(Favorite::getCreatedAt));
		List<Long> articleIds = result.getRecords().stream().map(Favorite::getArticleId).distinct().toList();
		Map<Long, Article> articleMap = articleIds.isEmpty()
			? Map.of()
			: articleMapper.selectBatchIds(articleIds).stream().collect(Collectors.toMap(Article::getId, Function.identity()));
		List<FavoriteVO> records = result.getRecords().stream()
			.map(favorite -> toVO(favorite, articleMap.get(favorite.getArticleId())))
			.toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	private Article requireArticle(Long articleId) {
		Article article = articleMapper.selectById(articleId);
		if (article == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "article not found");
		}
		return article;
	}

	private FavoriteVO toVO(Favorite favorite, Article article) {
		return FavoriteVO.builder()
			.articleId(favorite.getArticleId())
			.title(article != null ? article.getTitle() : null)
			.summary(article != null ? article.getSummary() : null)
			.tags(article != null ? article.getTags() : null)
			.coverUrl(article != null ? article.getCoverUrl() : null)
			.authorName(article != null ? article.getAuthorName() : null)
			.publishTime(article != null ? article.getPublishTime() : null)
			.favoritedAt(favorite.getCreatedAt())
			.build();
	}

	private void initializeFavoriteCounter(Long articleId, Long fallbackValue) {
		stringRedisTemplate.opsForValue().setIfAbsent(
			RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + articleId,
			String.valueOf(Math.max(0L, fallbackValue == null ? 0L : fallbackValue)));
	}

	private void decrementFavoriteCounter(Long articleId) {
		String key = RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + articleId;
		String value = stringRedisTemplate.opsForValue().get(key);
		long current = 0L;
		if (value != null) {
			try {
				current = Long.parseLong(value);
			} catch (NumberFormatException exception) {
				current = 0L;
			}
		}
		stringRedisTemplate.opsForValue().set(key, String.valueOf(Math.max(0L, current - 1)));
	}

	private void ensureHotScoreInitialized(Article article) {
		String member = String.valueOf(article.getId());
		Double currentScore = stringRedisTemplate.opsForZSet().score(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, member);
		if (currentScore != null) {
			return;
		}

		long favoriteCount = article.getFavoriteCount() == null ? 0L : article.getFavoriteCount();
		String favoriteValue = stringRedisTemplate.opsForValue().get(RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + article.getId());
		if (favoriteValue != null) {
			try {
				favoriteCount = Long.parseLong(favoriteValue);
			} catch (NumberFormatException exception) {
				favoriteCount = article.getFavoriteCount() == null ? 0L : article.getFavoriteCount();
			}
		}

		long viewCount = article.getViewCount() == null ? 0L : article.getViewCount();
		String viewValue = stringRedisTemplate.opsForValue().get(RedisKeyConstants.ARTICLE_VIEW_PREFIX + article.getId());
		if (viewValue != null) {
			try {
				viewCount = Long.parseLong(viewValue);
			} catch (NumberFormatException exception) {
				viewCount = article.getViewCount() == null ? 0L : article.getViewCount();
			}
		}

		long likeCount = 0L;
		String likeValue = stringRedisTemplate.opsForValue().get(RedisKeyConstants.ARTICLE_LIKE_PREFIX + article.getId());
		if (likeValue != null) {
			try {
				likeCount = Long.parseLong(likeValue);
			} catch (NumberFormatException exception) {
				likeCount = 0L;
			}
		}

		double score = viewCount + favoriteCount * 8D + likeCount * 5D;
		if (article.getIsHot() != null && article.getIsHot() == 1) {
			score += 100D;
		}
		stringRedisTemplate.opsForZSet().add(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, member, score);
	}

	private void sendMetricEvent(Long articleId, Long userId, long favoriteDelta) {
		ArticleMetricMessageDTO event = new ArticleMetricMessageDTO();
		event.setArticleId(articleId);
		event.setUserId(userId);
		event.setFavoriteDelta(favoriteDelta);
		event.setCreatedTime(java.time.LocalDateTime.now());
		mqProducer.sendArticleMetric(event);
	}
}