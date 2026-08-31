package com.example.server.service.impl;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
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
import com.example.server.dto.MediaItemDTO;
import com.example.server.dto.SubmissionAddDTO;
import com.example.server.dto.SubmissionUpdateDTO;
import com.example.server.entity.Article;
import com.example.server.entity.ArticleContent;
import com.example.server.entity.ArticleTagRel;
import com.example.server.entity.Category;
import com.example.server.entity.Tag;
import com.example.server.entity.User;
import com.example.server.entity.UserProfile;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.ArticleContentMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.ArticleTagRelMapper;
import com.example.server.mapper.CategoryMapper;
import com.example.server.mapper.TagMapper;
import com.example.server.mapper.UserMapper;
import com.example.server.mapper.UserProfileMapper;
import com.example.server.model.ArticleSearchResult;
import com.example.server.service.ArticleService;
import com.example.server.service.ArticleSearchService;
import com.example.server.mq.dto.ArticleMetricMessageDTO;
import com.example.server.mq.dto.UserNotifyMessageDTO;
import com.example.server.mq.service.MqProducer;
import com.example.server.vo.ArticleDetailVO;
import com.example.server.vo.ArticleListVO;
import com.example.server.vo.MediaItemVO;
import com.example.server.vo.SubmissionVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class ArticleServiceImpl implements ArticleService {

	private static final int STATUS_PUBLISHED = 1;
	private static final int STATUS_OFFLINE = 2;
	private static final int STATUS_PENDING = 0;
	private static final int ARTICLE_COVER_SINGLE = 1;
	private static final int ARTICLE_COVER_NONE = 3;
	private static final int ARTICLE_CONTENT_RICH_TEXT = 1;
	private static final double HOT_SCORE_HOT_FLAG_BOOST = 100D;
	private static final double HOT_SCORE_VIEW_WEIGHT = 1D;
	private static final double HOT_SCORE_FAVORITE_WEIGHT = 8D;
	private static final double HOT_SCORE_LIKE_WEIGHT = 5D;
	private static final double HOT_SCORE_SHARE_WEIGHT = 10D;
	private static final String SUBMISSION_SOURCE = "用户投稿";

	private final ArticleMapper articleMapper;
	private final ArticleContentMapper articleContentMapper;
	private final ArticleTagRelMapper articleTagRelMapper;
	private final TagMapper tagMapper;
	private final CategoryMapper categoryMapper;
	private final UserMapper userMapper;
	private final UserProfileMapper userProfileMapper;
	private final StringRedisTemplate stringRedisTemplate;
	private final MqProducer mqProducer;
	private final ObjectMapper objectMapper;
	private final ArticleSearchService articleSearchService;
	private final ArticleSearchIndexService articleSearchIndexService;

	public ArticleServiceImpl(ArticleMapper articleMapper,
			ArticleContentMapper articleContentMapper,
			ArticleTagRelMapper articleTagRelMapper,
			TagMapper tagMapper,
			CategoryMapper categoryMapper,
			UserMapper userMapper,
			UserProfileMapper userProfileMapper,
			StringRedisTemplate stringRedisTemplate,
			MqProducer mqProducer,
			ObjectMapper objectMapper,
			ArticleSearchService articleSearchService,
			ArticleSearchIndexService articleSearchIndexService) {
		this.articleMapper = articleMapper;
		this.articleContentMapper = articleContentMapper;
		this.articleTagRelMapper = articleTagRelMapper;
		this.tagMapper = tagMapper;
		this.categoryMapper = categoryMapper;
		this.userMapper = userMapper;
		this.userProfileMapper = userProfileMapper;
		this.stringRedisTemplate = stringRedisTemplate;
		this.mqProducer = mqProducer;
		this.objectMapper = objectMapper;
		this.articleSearchService = articleSearchService;
		this.articleSearchIndexService = articleSearchIndexService;
	}

	@Override
	public PageResult<ArticleListVO> pageQuery(ArticleQueryDTO articleQueryDTO) {
		PageResult<ArticleListVO> esResult = queryByElasticsearch(articleQueryDTO, false);
		if (esResult != null) {
			return esResult;
		}
		Page<Article> page = new Page<>(articleQueryDTO.getPageNum(), articleQueryDTO.getPageSize());
		LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
			.eq(StringUtils.hasText(articleQueryDTO.getAuthorName()), Article::getAuthorName, articleQueryDTO.getAuthorName())
			.eq(articleQueryDTO.getCategoryId() != null, Article::getCategoryId, articleQueryDTO.getCategoryId())
			.eq(articleQueryDTO.getStatus() != null, Article::getStatus, articleQueryDTO.getStatus())
			.orderByDesc(Article::getIsTop, Article::getPublishTime, Article::getUpdatedAt);
		applyKeywordFilter(wrapper, articleQueryDTO.getKeyword());
		applyTagFilter(wrapper, articleQueryDTO.getTag());
		Page<Article> result = articleMapper.selectPage(page, wrapper);
		Map<Long, String> tagMap = buildArticleTagMap(result.getRecords().stream().map(Article::getId).toList());

		List<ArticleListVO> records = result.getRecords().stream()
			.map(article -> toListVO(article, tagMap.get(article.getId())))
			.toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	public PageResult<ArticleListVO> pagePublishedArticles(ArticleQueryDTO articleQueryDTO) {
		PageResult<ArticleListVO> esResult = queryByElasticsearch(articleQueryDTO, true);
		if (esResult != null) {
			return esResult;
		}
		Page<Article> page = new Page<>(articleQueryDTO.getPageNum(), articleQueryDTO.getPageSize());
		LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
			.eq(StringUtils.hasText(articleQueryDTO.getAuthorName()), Article::getAuthorName, articleQueryDTO.getAuthorName())
			.eq(articleQueryDTO.getCategoryId() != null, Article::getCategoryId, articleQueryDTO.getCategoryId())
			.eq(Article::getStatus, STATUS_PUBLISHED)
			.orderByDesc(Article::getIsTop, Article::getPublishTime, Article::getUpdatedAt);
		applyKeywordFilter(wrapper, articleQueryDTO.getKeyword());
		applyTagFilter(wrapper, articleQueryDTO.getTag());
		Page<Article> result = articleMapper.selectPage(page, wrapper);
		Map<Long, String> tagMap = buildArticleTagMap(result.getRecords().stream().map(Article::getId).toList());

		List<ArticleListVO> records = result.getRecords().stream()
			.map(article -> toListVO(article, tagMap.get(article.getId())))
			.toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	public List<ArticleListVO> listHotArticles(int limit) {
		if (limit <= 0) {
			return List.of();
		}
		String cacheKey = RedisKeyConstants.HOT_ARTICLE_LIST_PREFIX + limit;
		List<ArticleListVO> cached = getCachedHotArticles(cacheKey);
		if (cached != null) {
			return cached;
		}

		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, STATUS_PUBLISHED)
			.orderByDesc(Article::getIsHot,
				Article::getLikeCount,
				Article::getFavoriteCount,
				Article::getViewCount,
				Article::getShareCount,
				Article::getPublishTime,
				Article::getUpdatedAt)
			.last("limit " + limit));
		Map<Long, String> tagMap = buildArticleTagMap(articles.stream().map(Article::getId).toList());
		List<ArticleListVO> result = articles.stream()
			.map(article -> toListVO(article, tagMap.get(article.getId())))
			.toList();
		cacheHotArticles(cacheKey, result);
		return result;
	}

	@Override
	public List<ArticleListVO> listLatestArticles(int limit) {
		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, STATUS_PUBLISHED)
			.orderByDesc(Article::getPublishTime, Article::getUpdatedAt)
			.last("limit " + limit));
		Map<Long, String> tagMap = buildArticleTagMap(articles.stream().map(Article::getId).toList());
		return articles.stream().map(article -> toListVO(article, tagMap.get(article.getId()))).toList();
	}

	@Override
	public ArticleDetailVO getDetail(Long id) {
		return getDetail(id, null);
	}

	@Override
	public ArticleDetailVO getDetail(Long id, Long currentUserId) {
		Article article = requireArticle(id);
		ArticleContent content = articleContentMapper.selectById(id);
		return toDetailVO(article, content, currentUserId, resolveArticleTags(article));
	}

	@Override
	public ArticleDetailVO getPublishedDetail(Long id) {
		return getPublishedDetail(id, null);
	}

	@Override
	public ArticleDetailVO getPublishedDetail(Long id, Long currentUserId) {
		Article article = requirePublishedArticle(id);
		ArticleContent content = articleContentMapper.selectById(id);
		return toDetailVO(article, content, currentUserId, resolveArticleTags(article));
	}

	@Override
	@Transactional
	public void recordView(Long id) {
		Article article = requirePublishedArticle(id);
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_VIEW_PREFIX + id, article.getViewCount());
		incrementHotScore(article.getId(), HOT_SCORE_VIEW_WEIGHT);
		stringRedisTemplate.opsForValue().increment(RedisKeyConstants.ARTICLE_VIEW_PREFIX + id);
		sendMetricEvent(id, null, 1L, 0L, 0L, 0L);
	}

	@Override
	@Transactional
	public long recordShare(Long id) {
		Article article = requirePublishedArticle(id);
		initializeCounterIfAbsent(RedisKeyConstants.ARTICLE_SHARE_PREFIX + id, article.getShareCount());
		incrementCounter(RedisKeyConstants.ARTICLE_SHARE_PREFIX + id, 1L);
		incrementHotScore(article.getId(), HOT_SCORE_SHARE_WEIGHT);
		sendMetricEvent(id, null, 0L, 0L, 0L, 1L);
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
			sendMetricEvent(articleId, userId, 0L, 0L, 1L, 0L);
					if (article.getAuthorUserId() != null && !article.getAuthorUserId().equals(userId)) {
						mqProducer.sendNotify(UserNotifyMessageDTO.builder()
					.bizType("article_like")
					.receiverUserId(article.getAuthorUserId())
					.actorUserId(userId)
					.articleId(articleId)
					.title("文章收到新点赞")
					.content("你的文章《" + article.getTitle() + "》被点赞了")
					.createdTime(LocalDateTime.now())
					.build());
			}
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
			sendMetricEvent(articleId, userId, 0L, 0L, -1L, 0L);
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
		syncArticleTagRelations(article.getId(), articleAddDTO.getTags());
		syncRedisMetrics(article);
		clearHotArticleCache();

		ArticleContent content = new ArticleContent();
		applyContent(content, article.getId(), articleAddDTO.getContentHtml(), articleAddDTO.getContentText(),
			articleAddDTO.getVideoUrl(), articleAddDTO.getAttachmentsJson());
		articleContentMapper.insert(content);
		if (article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED) {
			articleSearchIndexService.upsertArticle(article);
		}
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
		syncArticleTagRelations(id, articleUpdateDTO.getTags());
		syncRedisMetrics(article);
		clearHotArticleCache();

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
		if (article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED) {
			articleSearchIndexService.upsertArticle(article);
		} else {
			articleSearchIndexService.removeArticle(id);
		}
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Article article = requireArticle(id);
		articleMapper.deleteById(id);
		articleContentMapper.deleteById(id);
		articleTagRelMapper.delete(new LambdaQueryWrapper<ArticleTagRel>().eq(ArticleTagRel::getArticleId, id));
		removeRedisMetrics(article.getId());
		clearHotArticleCache();
		articleSearchIndexService.removeArticle(id);
	}

	@Override
	@Transactional
	public void publish(Long id) {
		Article article = requireArticle(id);
		article.setStatus(STATUS_PUBLISHED);
		article.setPublishTime(LocalDateTime.now());
		articleMapper.updateById(article);
		syncRedisMetrics(article);
		clearHotArticleCache();
		articleSearchIndexService.upsertArticle(article);
	}

	@Override
	@Transactional
	public void offline(Long id) {
		Article article = requireArticle(id);
		article.setStatus(STATUS_OFFLINE);
		articleMapper.updateById(article);
		stringRedisTemplate.opsForZSet().remove(RedisKeyConstants.ARTICLE_HOT_SCORE_ZSET, String.valueOf(id));
		clearHotArticleCache();
		articleSearchIndexService.removeArticle(id);
	}

	@Override
	@Transactional
	public void top(Long id) {
		Article article = requireArticle(id);
		article.setIsTop(1);
		articleMapper.updateById(article);
		clearHotArticleCache();
	}

	@Override
	@Transactional
	public void untop(Long id) {
		Article article = requireArticle(id);
		article.setIsTop(0);
		articleMapper.updateById(article);
		clearHotArticleCache();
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

	private PageResult<ArticleListVO> queryByElasticsearch(ArticleQueryDTO articleQueryDTO, boolean publishedOnly) {
		if (!StringUtils.hasText(articleQueryDTO.getKeyword()) || StringUtils.hasText(articleQueryDTO.getTag())) {
			return null;
		}
		Integer status = publishedOnly ? STATUS_PUBLISHED : articleQueryDTO.getStatus();
		ArticleSearchResult searchResult = articleSearchService.searchArticleIds(
			articleQueryDTO.getKeyword(),
			articleQueryDTO.getTag(),
			articleQueryDTO.getCategoryId(),
			articleQueryDTO.getAuthorName(),
			status,
			articleQueryDTO.getPageNum(),
			articleQueryDTO.getPageSize());
		if (searchResult.articleIds().isEmpty()) {
			return null;
		}

		List<Article> records = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.in(Article::getId, searchResult.articleIds()));
		if (records.isEmpty()) {
			return null;
		}
		Map<Long, Article> articleMap = records.stream()
			.collect(Collectors.toMap(Article::getId, item -> item, (left, right) -> left));
		List<Article> ordered = searchResult.articleIds().stream()
			.map(articleMap::get)
			.filter(Objects::nonNull)
			.toList();

		Map<Long, String> tagMap = buildArticleTagMap(ordered.stream().map(Article::getId).toList());
		List<ArticleListVO> data = ordered.stream()
			.map(article -> toListVO(article, tagMap.get(article.getId())))
			.toList();
		return new PageResult<>(searchResult.total(), articleQueryDTO.getPageNum(), articleQueryDTO.getPageSize(), data);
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

	private ArticleListVO toListVO(Article article, String tags) {
		ArticleMetrics metrics = resolveMetrics(article);
		return ArticleListVO.builder()
			.id(article.getId())
			.categoryId(article.getCategoryId())
			.title(article.getTitle())
			.summary(article.getSummary())
			.tags(tags)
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

	private ArticleDetailVO toDetailVO(Article article, ArticleContent content, Long currentUserId, String tags) {
		ArticleMetrics metrics = resolveMetrics(article);
		return ArticleDetailVO.builder()
			.id(article.getId())
			.categoryId(article.getCategoryId())
			.title(article.getTitle())
			.summary(article.getSummary())
			.tags(tags)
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

	private List<ArticleListVO> getCachedHotArticles(String cacheKey) {
		String cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
		if (!StringUtils.hasText(cachedJson)) {
			return null;
		}
		try {
			return objectMapper.readValue(cachedJson, new TypeReference<List<ArticleListVO>>() {
			});
		} catch (Exception exception) {
			stringRedisTemplate.delete(cacheKey);
			return null;
		}
	}

	private void cacheHotArticles(String cacheKey, List<ArticleListVO> result) {
		try {
			stringRedisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(result), 120, TimeUnit.SECONDS);
		} catch (Exception exception) {
			// Ignore cache serialization failure to keep query path available.
		}
	}

	private void clearHotArticleCache() {
		Set<String> keys = stringRedisTemplate.keys(RedisKeyConstants.HOT_ARTICLE_LIST_PREFIX + "*");
		if (keys != null && !keys.isEmpty()) {
			stringRedisTemplate.delete(keys);
		}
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

	private List<String> parseTagNames(String rawTags) {
		if (!StringUtils.hasText(rawTags)) {
			return List.of();
		}
		return java.util.Arrays.stream(rawTags.split("[,，\\n\\r\\t]+"))
			.map(String::trim)
			.filter(StringUtils::hasText)
			.distinct()
			.limit(8)
			.toList();
	}

	private void syncArticleTagRelations(Long articleId, String rawTags) {
		List<String> tagNames = parseTagNames(rawTags);
		articleTagRelMapper.delete(new LambdaQueryWrapper<ArticleTagRel>().eq(ArticleTagRel::getArticleId, articleId));
		if (tagNames.isEmpty()) {
			return;
		}
		List<Long> tagIds = resolveTagIds(tagNames);
		for (Long tagId : tagIds) {
			ArticleTagRel rel = new ArticleTagRel();
			rel.setArticleId(articleId);
			rel.setTagId(tagId);
			articleTagRelMapper.insert(rel);
		}
	}

	private List<Long> resolveTagIds(List<String> tagNames) {
		List<Tag> existing = tagMapper.selectList(new LambdaQueryWrapper<Tag>().in(Tag::getName, tagNames));
		Map<String, Long> tagIdMap = existing.stream().collect(Collectors.toMap(Tag::getName, Tag::getId, (left, right) -> left));
		for (String tagName : tagNames) {
			if (tagIdMap.containsKey(tagName)) {
				continue;
			}
			Tag tag = new Tag();
			tag.setName(tagName);
			tag.setSortNo(0);
			tag.setStatus(1);
			tagMapper.insert(tag);
			tagIdMap.put(tagName, tag.getId());
		}
		return tagNames.stream().map(tagIdMap::get).filter(Objects::nonNull).toList();
	}

	private Map<Long, String> buildArticleTagMap(List<Long> articleIds) {
		if (articleIds == null || articleIds.isEmpty()) {
			return Map.of();
		}
		List<ArticleTagRel> relations = articleTagRelMapper.selectList(new LambdaQueryWrapper<ArticleTagRel>()
			.in(ArticleTagRel::getArticleId, articleIds)
			.orderByAsc(ArticleTagRel::getId));
		if (relations.isEmpty()) {
			return Map.of();
		}
		List<Long> tagIds = relations.stream().map(ArticleTagRel::getTagId).distinct().toList();
		Map<Long, String> tagNameMap = tagMapper.selectBatchIds(tagIds).stream()
			.collect(Collectors.toMap(Tag::getId, Tag::getName, (left, right) -> left));
		Map<Long, List<String>> grouped = new HashMap<>();
		for (ArticleTagRel rel : relations) {
			String tagName = tagNameMap.get(rel.getTagId());
			if (!StringUtils.hasText(tagName)) {
				continue;
			}
			grouped.computeIfAbsent(rel.getArticleId(), key -> new ArrayList<>()).add(tagName);
		}
		Map<Long, String> result = new HashMap<>();
		for (Map.Entry<Long, List<String>> entry : grouped.entrySet()) {
			result.put(entry.getKey(), String.join(",", entry.getValue()));
		}
		return result;
	}

	private String resolveArticleTags(Article article) {
		Map<Long, String> tagMap = buildArticleTagMap(List.of(article.getId()));
		String tags = tagMap.get(article.getId());
		return StringUtils.hasText(tags) ? tags : article.getTags();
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
			.apply("EXISTS (SELECT 1 FROM article_tag_rel atr JOIN article_tags t ON t.id = atr.tag_id AND t.deleted = 0 WHERE atr.article_id = articles.id AND t.name LIKE {0})", contentKeyword)
			.or()
			.like(Article::getAuthorName, trimmedKeyword)
			.or()
			.like(Article::getSourceName, trimmedKeyword));
	}

	@Override
	public PageResult<SubmissionVO> pageMySubmissions(Long userId, Long pageNum, Long pageSize) {
		Page<Article> page = new Page<>(pageNum, pageSize);
		Page<Article> result = articleMapper.selectPage(page, new LambdaQueryWrapper<Article>()
			.eq(Article::getAuthorUserId, userId)
			.eq(Article::getSourceName, SUBMISSION_SOURCE)
			.orderByDesc(Article::getUpdatedAt));
		Map<Long, String> tagMap = buildArticleTagMap(result.getRecords().stream().map(Article::getId).toList());
		List<SubmissionVO> records = result.getRecords().stream()
			.map(article -> SubmissionVO.builder()
				.id(article.getId())
				.categoryId(article.getCategoryId())
				.title(article.getTitle())
				.summary(article.getSummary())
				.tags(tagMap.getOrDefault(article.getId(), article.getTags()))
				.status(article.getStatus())
				.createdAt(article.getCreatedAt())
				.updatedAt(article.getUpdatedAt())
				.build())
			.toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	@Transactional
	public void createSubmission(Long userId, SubmissionAddDTO submissionAddDTO) {
		User user = userMapper.selectById(userId);
		if (user == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "user not found");
		}
		Article article = new Article();
		article.setAuthorUserId(userId);
		article.setAuthorName(user.getNickname() != null ? user.getNickname() : user.getUsername());
		article.setTitle(submissionAddDTO.getTitle());
		article.setSummary(submissionAddDTO.getSummary());
		article.setTags(submissionAddDTO.getTags());
		article.setSourceName(SUBMISSION_SOURCE);
		article.setCoverUrl(submissionAddDTO.getCoverUrl());
		article.setCategoryId(submissionAddDTO.getCategoryId());
		article.setStatus(STATUS_PENDING);
		article.setViewCount(0L);
		article.setCommentCount(0L);
		article.setLikeCount(0L);
		article.setFavoriteCount(0L);
		article.setShareCount(0L);
		article.setIsTop(0);
		article.setIsHot(0);
		articleMapper.insert(article);
		insertArticleContent(article.getId(), submissionAddDTO.getContentText());
		if (StringUtils.hasText(submissionAddDTO.getTags())) {
			List<String> tagNames = java.util.Arrays.stream(submissionAddDTO.getTags().split("[,，]+"))
				.map(String::trim)
				.filter(StringUtils::hasText)
				.toList();
			List<Long> tagIds = resolveTagIds(tagNames);
			for (Long tagId : tagIds) {
				ArticleTagRel rel = new ArticleTagRel();
				rel.setArticleId(article.getId());
				rel.setTagId(tagId);
				articleTagRelMapper.insert(rel);
			}
		}
	}

	@Override
	@Transactional
	public void updateMySubmission(Long userId, Long submissionId, SubmissionUpdateDTO submissionUpdateDTO) {
		Article article = requireArticle(submissionId);
		if (!article.getAuthorUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot update other user's submission");
		}
		if (article.getStatus() != null && !article.getStatus().equals(STATUS_PENDING)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "can only update pending submissions");
		}
		article.setTitle(submissionUpdateDTO.getTitle());
		article.setSummary(submissionUpdateDTO.getSummary());
		article.setTags(submissionUpdateDTO.getTags());
		article.setCategoryId(submissionUpdateDTO.getCategoryId());
		article.setCoverUrl(submissionUpdateDTO.getCoverUrl());
		articleMapper.updateById(article);
		updateArticleContent(article.getId(), submissionUpdateDTO.getContentText());
		articleTagRelMapper.delete(new LambdaQueryWrapper<ArticleTagRel>().eq(ArticleTagRel::getArticleId, article.getId()));
		if (StringUtils.hasText(submissionUpdateDTO.getTags())) {
			List<String> tagNames = java.util.Arrays.stream(submissionUpdateDTO.getTags().split("[,，]+"))
				.map(String::trim)
				.filter(StringUtils::hasText)
				.toList();
			List<Long> tagIds = resolveTagIds(tagNames);
			for (Long tagId : tagIds) {
				ArticleTagRel rel = new ArticleTagRel();
				rel.setArticleId(article.getId());
				rel.setTagId(tagId);
				articleTagRelMapper.insert(rel);
			}
		}
	}

	@Override
	@Transactional
	public void deleteMySubmission(Long userId, Long submissionId) {
		Article article = requireArticle(submissionId);
		if (!article.getAuthorUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot delete other user's submission");
		}
		article.setDeleted(1);
		articleMapper.updateById(article);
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
				query.apply("EXISTS (SELECT 1 FROM article_tag_rel atr JOIN article_tags t ON t.id = atr.tag_id AND t.deleted = 0 WHERE atr.article_id = articles.id AND t.name = {0})", tag);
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

	private void sendMetricEvent(Long articleId,
			Long userId,
			long viewDelta,
			long favoriteDelta,
			long likeDelta,
			long shareDelta) {
		ArticleMetricMessageDTO event = new ArticleMetricMessageDTO();
		event.setArticleId(articleId);
		event.setUserId(userId);
		event.setViewDelta(viewDelta);
		event.setFavoriteDelta(favoriteDelta);
		event.setLikeDelta(likeDelta);
		event.setShareDelta(shareDelta);
		event.setCreatedTime(LocalDateTime.now());
		mqProducer.sendArticleMetric(event);
	}

	private String toMediaJson(List<MediaItemDTO> mediaItems) {
		if (mediaItems == null || mediaItems.isEmpty()) {
			return null;
		}
		if (mediaItems.size() > 9) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "article media count cannot exceed 9");
		}
		List<MediaItemVO> normalized = mediaItems.stream().map(item -> {
			if (item == null || !StringUtils.hasText(item.getType()) || !StringUtils.hasText(item.getUrl())) {
				throw new BusinessException(ResultCode.BAD_REQUEST, "article media item is invalid");
			}
			String type = item.getType().trim().toLowerCase();
			if (!"image".equals(type) && !"video".equals(type)) {
				throw new BusinessException(ResultCode.BAD_REQUEST, "article media type must be image or video");
			}
			return MediaItemVO.builder().type(type).url(item.getUrl().trim()).build();
		}).toList();
		try {
			return objectMapper.writeValueAsString(normalized);
		} catch (IOException exception) {
			throw new BusinessException(ResultCode.SERVER_ERROR, "article media serialization failed");
		}
	}

	private void insertArticleContent(Long articleId, String contentText) {
		ArticleContent articleContent = new ArticleContent();
		articleContent.setArticleId(articleId);
		articleContent.setContentText(contentText);
		articleContentMapper.insert(articleContent);
	}

	private void updateArticleContent(Long articleId, String contentText) {
		ArticleContent existing = articleContentMapper.selectOne(new LambdaQueryWrapper<ArticleContent>()
			.eq(ArticleContent::getArticleId, articleId)
			.last("limit 1"));
		if (existing != null) {
			existing.setContentText(contentText);
			articleContentMapper.updateById(existing);
		} else {
			insertArticleContent(articleId, contentText);
		}
	}

	private record ArticleMetrics(long viewCount, long favoriteCount, long likeCount, long shareCount) {
	}
}