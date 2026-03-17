package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.RedisKeyConstants;
import com.example.server.common.ResultCode;
import com.example.server.dto.ArticleAddDTO;
import com.example.server.dto.ArticleQueryDTO;
import com.example.server.dto.ArticleUpdateDTO;
import com.example.server.entity.Article;
import com.example.server.entity.ArticleContent;
import com.example.server.entity.Category;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.ArticleContentMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.CategoryMapper;
import com.example.server.service.ArticleService;
import com.example.server.vo.ArticleDetailVO;
import com.example.server.vo.ArticleListVO;

@Service
public class ArticleServiceImpl implements ArticleService {

	private static final int STATUS_PUBLISHED = 1;
	private static final int STATUS_OFFLINE = 2;
	private static final double HOT_SCORE_HOT_FLAG_BOOST = 100D;
	private static final double HOT_SCORE_VIEW_WEIGHT = 1D;
	private static final double HOT_SCORE_FAVORITE_WEIGHT = 8D;
	private static final double HOT_SCORE_LIKE_WEIGHT = 5D;
	private static final double HOT_SCORE_SHARE_WEIGHT = 10D;

	private final ArticleMapper articleMapper;
	private final ArticleContentMapper articleContentMapper;
	private final CategoryMapper categoryMapper;
	private final StringRedisTemplate stringRedisTemplate;

	public ArticleServiceImpl(ArticleMapper articleMapper,
			ArticleContentMapper articleContentMapper,
			CategoryMapper categoryMapper,
			StringRedisTemplate stringRedisTemplate) {
		this.articleMapper = articleMapper;
		this.articleContentMapper = articleContentMapper;
		this.categoryMapper = categoryMapper;
		this.stringRedisTemplate = stringRedisTemplate;
	}

	@Override
	public PageResult<ArticleListVO> pageQuery(ArticleQueryDTO articleQueryDTO) {
		Page<Article> page = new Page<>(articleQueryDTO.getPageNum(), articleQueryDTO.getPageSize());
		LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
			.eq(StringUtils.hasText(articleQueryDTO.getAuthorName()), Article::getAuthorName, articleQueryDTO.getAuthorName())
			.eq(articleQueryDTO.getCategoryId() != null, Article::getCategoryId, articleQueryDTO.getCategoryId())
			.eq(articleQueryDTO.getStatus() != null, Article::getStatus, articleQueryDTO.getStatus())
			.orderByDesc(Article::getIsTop, Article::getPublishTime, Article::getUpdatedAt);
		applyKeywordFilter(wrapper, articleQueryDTO.getKeyword());
		applyTagFilter(wrapper, articleQueryDTO.getTag());
		Page<Article> result = articleMapper.selectPage(page, wrapper);

		List<ArticleListVO> records = result.getRecords().stream()
			.map(this::toListVO)
			.toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	public PageResult<ArticleListVO> pagePublishedArticles(ArticleQueryDTO articleQueryDTO) {
		Page<Article> page = new Page<>(articleQueryDTO.getPageNum(), articleQueryDTO.getPageSize());
		LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
			.eq(StringUtils.hasText(articleQueryDTO.getAuthorName()), Article::getAuthorName, articleQueryDTO.getAuthorName())
			.eq(articleQueryDTO.getCategoryId() != null, Article::getCategoryId, articleQueryDTO.getCategoryId())
			.eq(Article::getStatus, STATUS_PUBLISHED)
			.orderByDesc(Article::getIsTop, Article::getPublishTime, Article::getUpdatedAt);
		applyKeywordFilter(wrapper, articleQueryDTO.getKeyword());
		applyTagFilter(wrapper, articleQueryDTO.getTag());
		Page<Article> result = articleMapper.selectPage(page, wrapper);

		List<ArticleListVO> records = result.getRecords().stream()
			.map(this::toListVO)
			.toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	public List<ArticleListVO> listHotArticles(int limit) {
		if (limit <= 0) {
			return List.of();
		}

		ensureLikeRanksInitialized();
		Set<String> rankedIds = stringRedisTemplate.opsForZSet()
			.reverseRange(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, 0, Math.max(limit - 1L, 0L));
		if (rankedIds == null || rankedIds.isEmpty()) {
			return List.of();
		}

		List<Long> articleIds = rankedIds.stream()
			.map(Long::valueOf)
			.toList();
		Map<Long, Article> articleMap = articleMapper.selectBatchIds(articleIds).stream()
			.filter(article -> article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED)
			.collect(Collectors.toMap(Article::getId, article -> article));

		List<ArticleListVO> result = new ArrayList<>();
		for (Long articleId : articleIds) {
			Article article = articleMap.get(articleId);
			if (article != null) {
				result.add(toListVO(article));
			}
		}
		return result;
	}

	@Override
	public List<ArticleListVO> listLatestArticles(int limit) {
		return articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, STATUS_PUBLISHED)
			.orderByDesc(Article::getPublishTime, Article::getUpdatedAt)
			.last("limit " + limit))
			.stream()
			.map(this::toListVO)
			.toList();
	}

	@Override
	public ArticleDetailVO getDetail(Long id) {
		return getDetail(id, null);
	}

	@Override
	public ArticleDetailVO getDetail(Long id, Long currentUserId) {
		Article article = requireArticle(id);
		ArticleContent content = articleContentMapper.selectById(id);
		return toDetailVO(article, content, currentUserId);
	}

	@Override
	public ArticleDetailVO getPublishedDetail(Long id) {
		return getPublishedDetail(id, null);
	}

	@Override
	public ArticleDetailVO getPublishedDetail(Long id, Long currentUserId) {
		Article article = requirePublishedArticle(id);
		ArticleContent content = articleContentMapper.selectById(id);
		return toDetailVO(article, content, currentUserId);
	}

	@Override
	@Transactional
	public void recordView(Long id) {
		Article article = requirePublishedArticle(id);
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_VIEW_PREFIX + id, article.getViewCount());
		incrementHotScore(article.getId(), HOT_SCORE_VIEW_WEIGHT);
		stringRedisTemplate.opsForValue().increment(RedisKeyConstants.ARTICLE_VIEW_PREFIX + id);
		article.setViewCount((article.getViewCount() == null ? 0L : article.getViewCount()) + 1);
		articleMapper.updateById(article);
	}

	@Override
	@Transactional
	public long recordShare(Long id) {
		Article article = requirePublishedArticle(id);
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_SHARE_PREFIX + id, article.getShareCount());
		incrementCounter(RedisKeyConstants.ARTICLE_SHARE_PREFIX + id, 1L);
		incrementHotScore(article.getId(), HOT_SCORE_SHARE_WEIGHT);
		return getShareCount(id);
	}

	@Override
	@Transactional
	public long like(Long articleId, Long userId) {
		Article article = requirePublishedArticle(articleId);
		Long changed = stringRedisTemplate.opsForSet()
			.add(RedisKeyConstants.ARTICLE_LIKE_USER_SET_PREFIX + articleId, String.valueOf(userId));
		if (changed != null && changed > 0) {
			incrementCounter(RedisKeyConstants.ARTICLE_LIKE_PREFIX + articleId, 1L);
			incrementLikeRank(articleId, 1D);
			incrementHotScore(articleId, HOT_SCORE_LIKE_WEIGHT);
		}
		return getLikeCount(articleId);
	}

	@Override
	@Transactional
	public long unlike(Long articleId, Long userId) {
		requirePublishedArticle(articleId);
		Long changed = stringRedisTemplate.opsForSet()
			.remove(RedisKeyConstants.ARTICLE_LIKE_USER_SET_PREFIX + articleId, String.valueOf(userId));
		if (changed != null && changed > 0) {
			decrementCounter(RedisKeyConstants.ARTICLE_LIKE_PREFIX + articleId, 1L);
			incrementLikeRank(articleId, -1D);
			incrementHotScore(articleId, -HOT_SCORE_LIKE_WEIGHT);
		}
		return getLikeCount(articleId);
	}

	@Override
	public boolean hasLiked(Long articleId, Long userId) {
		if (userId == null) {
			return false;
		}
		Boolean member = stringRedisTemplate.opsForSet()
			.isMember(RedisKeyConstants.ARTICLE_LIKE_USER_SET_PREFIX + articleId, String.valueOf(userId));
		return Boolean.TRUE.equals(member);
	}

	@Override
	@Transactional
	public void create(ArticleAddDTO articleAddDTO) {
		requireCategory(articleAddDTO.getCategoryId());
		Article article = new Article();
		applyArticle(article, articleAddDTO);
		if (STATUS_PUBLISHED == articleAddDTO.getStatus()) {
			article.setPublishTime(LocalDateTime.now());
		}
		article.setViewCount(0L);
		article.setFavoriteCount(0L);
		article.setLikeCount(0L);
		article.setShareCount(0L);
		article.setCommentCount(0L);
		articleMapper.insert(article);
		syncRedisMetrics(article);

		ArticleContent content = new ArticleContent();
		applyContent(content, article.getId(), articleAddDTO.getContentHtml(), articleAddDTO.getContentText(),
			articleAddDTO.getVideoUrl(), articleAddDTO.getAttachmentsJson());
		articleContentMapper.insert(content);
	}

	@Override
	@Transactional
	public void update(Long id, ArticleUpdateDTO articleUpdateDTO) {
		requireCategory(articleUpdateDTO.getCategoryId());
		Article article = requireArticle(id);
		applyArticle(article, articleUpdateDTO);
		if (STATUS_PUBLISHED == articleUpdateDTO.getStatus() && article.getPublishTime() == null) {
			article.setPublishTime(LocalDateTime.now());
		}
		articleMapper.updateById(article);
		syncRedisMetrics(article);

		ArticleContent content = articleContentMapper.selectById(id);
		if (content == null) {
			content = new ArticleContent();
			applyContent(content, id, articleUpdateDTO.getContentHtml(), articleUpdateDTO.getContentText(),
				articleUpdateDTO.getVideoUrl(), articleUpdateDTO.getAttachmentsJson());
			articleContentMapper.insert(content);
		} else {
			applyContent(content, id, articleUpdateDTO.getContentHtml(), articleUpdateDTO.getContentText(),
				articleUpdateDTO.getVideoUrl(), articleUpdateDTO.getAttachmentsJson());
			articleContentMapper.updateById(content);
		}
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Article article = requireArticle(id);
		articleMapper.deleteById(id);
		articleContentMapper.deleteById(id);
		removeRedisMetrics(article.getId());
	}

	@Override
	@Transactional
	public void publish(Long id) {
		Article article = requireArticle(id);
		article.setStatus(STATUS_PUBLISHED);
		article.setPublishTime(LocalDateTime.now());
		articleMapper.updateById(article);
		syncRedisMetrics(article);
	}

	@Override
	@Transactional
	public void offline(Long id) {
		Article article = requireArticle(id);
		article.setStatus(STATUS_OFFLINE);
		articleMapper.updateById(article);
		stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(id));
	}

	@Override
	@Transactional
	public void top(Long id) {
		Article article = requireArticle(id);
		article.setIsTop(1);
		articleMapper.updateById(article);
	}

	@Override
	@Transactional
	public void untop(Long id) {
		Article article = requireArticle(id);
		article.setIsTop(0);
		articleMapper.updateById(article);
	}

	private void applyArticle(Article article, ArticleAddDTO dto) {
		article.setCategoryId(dto.getCategoryId());
		article.setTitle(dto.getTitle());
		article.setTags(normalizeTags(dto.getTags()));
		article.setCoverType(dto.getCoverType());
		article.setCoverUrl(dto.getCoverUrl());
		article.setAuthorName(dto.getAuthorName());
		article.setSourceName(dto.getSourceName());
		article.setContentType(dto.getContentType());
		article.setStatus(dto.getStatus());
		article.setIsTop(dto.getIsTop());
		article.setIsHot(dto.getIsHot());
	}

	private void applyArticle(Article article, ArticleUpdateDTO dto) {
		article.setCategoryId(dto.getCategoryId());
		article.setTitle(dto.getTitle());
		article.setTags(normalizeTags(dto.getTags()));
		article.setCoverType(dto.getCoverType());
		article.setCoverUrl(dto.getCoverUrl());
		article.setAuthorName(dto.getAuthorName());
		article.setSourceName(dto.getSourceName());
		article.setContentType(dto.getContentType());
		article.setStatus(dto.getStatus());
		article.setIsTop(dto.getIsTop());
		article.setIsHot(dto.getIsHot());
	}

	private void applyContent(ArticleContent content,
			Long articleId,
			String contentHtml,
			String contentText,
			String videoUrl,
			String attachmentsJson) {
		content.setArticleId(articleId);
		content.setContentHtml(contentHtml);
		content.setContentText(contentText);
		content.setVideoUrl(videoUrl);
		content.setAttachmentsJson(attachmentsJson);
	}

	private Category requireCategory(Long categoryId) {
		Category category = categoryMapper.selectById(categoryId);
		if (category == null) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "category does not exist");
		}
		return category;
	}

	private Article requireArticle(Long id) {
		Article article = articleMapper.selectById(id);
		if (article == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "article not found");
		}
		return article;
	}

	private Article requirePublishedArticle(Long id) {
		Article article = requireArticle(id);
		if (article.getStatus() == null || article.getStatus() != STATUS_PUBLISHED) {
			throw new BusinessException(ResultCode.NOT_FOUND, "published article not found");
		}
		return article;
	}

	private ArticleListVO toListVO(Article article) {
		ArticleMetrics metrics = resolveMetrics(article);
		return ArticleListVO.builder()
			.id(article.getId())
			.categoryId(article.getCategoryId())
			.title(article.getTitle())
			.summary(article.getSummary())
			.tags(article.getTags())
			.coverUrl(article.getCoverUrl())
			.authorName(article.getAuthorName())
			.sourceName(article.getSourceName())
			.status(article.getStatus())
			.isTop(article.getIsTop())
			.isHot(article.getIsHot())
			.viewCount(metrics.viewCount())
			.favoriteCount(metrics.favoriteCount())
			.likeCount(metrics.likeCount())
			.shareCount(metrics.shareCount())
			.commentCount(article.getCommentCount())
			.publishTime(article.getPublishTime())
			.updatedAt(article.getUpdatedAt())
			.build();
	}

	private ArticleDetailVO toDetailVO(Article article, ArticleContent content, Long currentUserId) {
		ArticleMetrics metrics = resolveMetrics(article);
		return ArticleDetailVO.builder()
			.id(article.getId())
			.categoryId(article.getCategoryId())
			.title(article.getTitle())
			.summary(article.getSummary())
			.tags(article.getTags())
			.coverType(article.getCoverType())
			.coverUrl(article.getCoverUrl())
			.authorName(article.getAuthorName())
			.sourceName(article.getSourceName())
			.contentType(article.getContentType())
			.status(article.getStatus())
			.isTop(article.getIsTop())
			.isHot(article.getIsHot())
			.viewCount(metrics.viewCount())
			.favoriteCount(metrics.favoriteCount())
			.likeCount(metrics.likeCount())
			.shareCount(metrics.shareCount())
			.commentCount(article.getCommentCount())
			.liked(hasLiked(article.getId(), currentUserId))
			.publishTime(article.getPublishTime())
			.contentHtml(content != null ? content.getContentHtml() : null)
			.contentText(content != null ? content.getContentText() : null)
			.videoUrl(content != null ? content.getVideoUrl() : null)
			.attachmentsJson(content != null ? content.getAttachmentsJson() : null)
			.createdAt(article.getCreatedAt())
			.updatedAt(article.getUpdatedAt())
			.build();
	}

	private void ensureHotScoresInitialized() {
		Long size = stringRedisTemplate.opsForZSet().zCard(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET);
		if (size != null && size > 0) {
			return;
		}

		articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, STATUS_PUBLISHED))
			.forEach(this::syncRedisMetrics);
	}

	private void ensureLikeRanksInitialized() {
		Long size = stringRedisTemplate.opsForZSet().zCard(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET);
		if (size != null && size > 0) {
			return;
		}

		articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, STATUS_PUBLISHED)
			.orderByDesc(Article::getLikeCount, Article::getPublishTime, Article::getUpdatedAt))
			.forEach(this::syncRedisMetrics);
	}

	private void syncRedisMetrics(Article article) {
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_VIEW_PREFIX + article.getId(), article.getViewCount());
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + article.getId(), article.getFavoriteCount());
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_LIKE_PREFIX + article.getId(), article.getLikeCount());
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_SHARE_PREFIX + article.getId(), article.getShareCount());
		if (article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED) {
			stringRedisTemplate.opsForZSet().add(
				RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET,
				String.valueOf(article.getId()),
				Math.max(0L, article.getLikeCount() == null ? 0L : article.getLikeCount()));
			stringRedisTemplate.opsForZSet().add(
				RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET,
				String.valueOf(article.getId()),
				calculateHotScore(article));
		} else {
			stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, String.valueOf(article.getId()));
			stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(article.getId()));
		}
	}

	private void removeRedisMetrics(Long articleId) {
		stringRedisTemplate.delete(List.of(
			RedisKeyConstants.ARTICLE_VIEW_PREFIX + articleId,
			RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + articleId,
			RedisKeyConstants.ARTICLE_LIKE_PREFIX + articleId,
			RedisKeyConstants.ARTICLE_SHARE_PREFIX + articleId,
			RedisKeyConstants.ARTICLE_LIKE_USER_SET_PREFIX + articleId));
		stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, String.valueOf(articleId));
		stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(articleId));
	}

	private ArticleMetrics resolveMetrics(Article article) {
		long viewCount = getCounter(RedisKeyConstants.ARTICLE_VIEW_PREFIX + article.getId(), article.getViewCount());
		long favoriteCount = getCounter(RedisKeyConstants.ARTICLE_FAVORITE_PREFIX + article.getId(), article.getFavoriteCount());
		long likeCount = getCounter(RedisKeyConstants.ARTICLE_LIKE_PREFIX + article.getId(), article.getLikeCount());
		long shareCount = getCounter(RedisKeyConstants.ARTICLE_SHARE_PREFIX + article.getId(), article.getShareCount());
		return new ArticleMetrics(viewCount, favoriteCount, likeCount, shareCount);
	}

	private double calculateHotScore(Article article) {
		ArticleMetrics metrics = resolveMetrics(article);
		double score = metrics.viewCount() * HOT_SCORE_VIEW_WEIGHT
			+ metrics.favoriteCount() * HOT_SCORE_FAVORITE_WEIGHT
			+ metrics.likeCount() * HOT_SCORE_LIKE_WEIGHT
			+ metrics.shareCount() * HOT_SCORE_SHARE_WEIGHT;
		if (article.getIsHot() != null && article.getIsHot() == 1) {
			score += HOT_SCORE_HOT_FLAG_BOOST;
		}
		return score;
	}

	private void initializeCounterIfAbsent(String key, Long fallbackValue) {
		stringRedisTemplate.opsForValue().setIfAbsent(key, String.valueOf(Math.max(0L, fallbackValue == null ? 0L : fallbackValue)));
	}

	private void incrementCounter(String key, long delta) {
		stringRedisTemplate.opsForValue().setIfAbsent(key, "0");
		stringRedisTemplate.opsForValue().increment(key, delta);
	}

	private void decrementCounter(String key, long delta) {
		long current = getCounter(key, 0L);
		long next = Math.max(0L, current - delta);
		stringRedisTemplate.opsForValue().set(key, String.valueOf(next));
	}

	private long getCounter(String key, Long fallbackValue) {
		String value = stringRedisTemplate.opsForValue().get(key);
		if (value == null) {
			initializeCounterIfAbsent(key, fallbackValue);
			return Math.max(0L, fallbackValue == null ? 0L : fallbackValue);
		}
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException exception) {
			long safeValue = Math.max(0L, fallbackValue == null ? 0L : fallbackValue);
			stringRedisTemplate.opsForValue().set(key, String.valueOf(safeValue));
			return safeValue;
		}
	}

	private long getLikeCount(Long articleId) {
		Article article = articleMapper.selectById(articleId);
		return getCounter(RedisKeyConstants.ARTICLE_LIKE_PREFIX + articleId, article != null ? article.getLikeCount() : 0L);
	}

	private void incrementLikeRank(Long articleId, double delta) {
		Article article = articleMapper.selectById(articleId);
		if (article == null || article.getStatus() == null || article.getStatus() != STATUS_PUBLISHED) {
			return;
		}
		stringRedisTemplate.opsForZSet().incrementScore(
			RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET,
			String.valueOf(articleId),
			delta);
		Double current = stringRedisTemplate.opsForZSet().score(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, String.valueOf(articleId));
		if (current != null && current < 0D) {
			stringRedisTemplate.opsForZSet().add(RedisKeyConstants.ARTICLE_LIKE_RANK_ZSET, String.valueOf(articleId), 0D);
		}
	}

	private String normalizeTags(String rawTags) {
		if (!StringUtils.hasText(rawTags)) {
			return null;
		}
		List<String> normalized = java.util.Arrays.stream(rawTags.split("[,，\\n\\r\\t]+"))
			.map(String::trim)
			.filter(StringUtils::hasText)
			.distinct()
			.limit(8)
			.toList();
		return normalized.isEmpty() ? null : String.join(",", normalized);
	}

	private void applyKeywordFilter(LambdaQueryWrapper<Article> wrapper, String keyword) {
		if (!StringUtils.hasText(keyword)) {
			return;
		}
		String trimmedKeyword = keyword.trim();
		String contentKeyword = "%" + trimmedKeyword + "%";
		wrapper.and(query -> query
			.like(Article::getTitle, trimmedKeyword)
			.or()
			.like(Article::getSummary, trimmedKeyword)
			.or()
			.like(Article::getTags, trimmedKeyword)
			.or()
			.like(Article::getAuthorName, trimmedKeyword)
			.or()
			.like(Article::getSourceName, trimmedKeyword)
			.or()
			.apply("EXISTS (SELECT 1 FROM news_article_content content WHERE content.article_id = news_article.id AND content.content_text LIKE {0})", contentKeyword));
	}

	private void applyTagFilter(LambdaQueryWrapper<Article> wrapper, String rawTags) {
		if (!StringUtils.hasText(rawTags)) {
			return;
		}
		List<String> tags = java.util.Arrays.stream(rawTags.split("[,，]+"))
			.map(String::trim)
			.filter(StringUtils::hasText)
			.distinct()
			.toList();
		if (tags.isEmpty()) {
			return;
		}
		wrapper.and(query -> {
			for (int index = 0; index < tags.size(); index += 1) {
				String tag = tags.get(index);
				if (index > 0) {
					query.or();
				}
				query.like(Article::getTags, tag);
			}
		});
	}

	private long getShareCount(Long articleId) {
		Article article = articleMapper.selectById(articleId);
		return getCounter(RedisKeyConstants.ARTICLE_SHARE_PREFIX + articleId, article != null ? article.getShareCount() : 0L);
	}

	private void incrementHotScore(Long articleId, double delta) {
		Article article = articleMapper.selectById(articleId);
		if (article == null || article.getStatus() == null || article.getStatus() != STATUS_PUBLISHED) {
			return;
		}
		stringRedisTemplate.opsForZSet().incrementScore(
			RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET,
			String.valueOf(articleId),
			delta);
		if (article.getIsHot() != null && article.getIsHot() == 1) {
			Double current = stringRedisTemplate.opsForZSet().score(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(articleId));
			if (current != null && current < HOT_SCORE_HOT_FLAG_BOOST) {
				syncRedisMetrics(article);
			}
		}
	}

	private record ArticleMetrics(long viewCount, long favoriteCount, long likeCount, long shareCount) {
	}
}