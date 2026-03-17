package com.example.server.service.impl;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.ResultCode;
import com.example.server.dto.MediaItemDTO;
import com.example.server.dto.SubmissionAddDTO;
import com.example.server.dto.SubmissionUpdateDTO;
import com.example.server.entity.Article;
import com.example.server.entity.ArticleContent;
import com.example.server.entity.Category;
import com.example.server.entity.NewsSubmission;
import com.example.server.entity.User;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.ArticleContentMapper;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.CategoryMapper;
import com.example.server.mapper.NewsSubmissionMapper;
import com.example.server.mapper.UserMapper;
import com.example.server.service.SubmissionService;
import com.example.server.vo.MediaItemVO;
import com.example.server.vo.SubmissionVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class SubmissionServiceImpl implements SubmissionService {

	private static final int STATUS_PUBLISHED = 1;
	private static final int ARTICLE_COVER_SINGLE = 1;
	private static final int ARTICLE_COVER_NONE = 3;
	private static final int ARTICLE_CONTENT_RICH_TEXT = 1;

	private final NewsSubmissionMapper newsSubmissionMapper;
	private final ArticleMapper articleMapper;
	private final ArticleContentMapper articleContentMapper;
	private final UserMapper userMapper;
	private final CategoryMapper categoryMapper;
	private final ObjectMapper objectMapper;

	public SubmissionServiceImpl(NewsSubmissionMapper newsSubmissionMapper,
			ArticleMapper articleMapper,
			ArticleContentMapper articleContentMapper,
			UserMapper userMapper,
			CategoryMapper categoryMapper,
			ObjectMapper objectMapper) {
		this.newsSubmissionMapper = newsSubmissionMapper;
		this.articleMapper = articleMapper;
		this.articleContentMapper = articleContentMapper;
		this.userMapper = userMapper;
		this.categoryMapper = categoryMapper;
		this.objectMapper = objectMapper;
	}

	@Override
	@Transactional
	public void create(Long userId, SubmissionAddDTO submissionAddDTO) {
		User user = requireUser(userId);
		NewsSubmission submission = new NewsSubmission();
		applySubmission(submission, userId, submissionAddDTO.getCategoryId(), submissionAddDTO.getTitle(), submissionAddDTO.getSummary(),
			submissionAddDTO.getTags(), submissionAddDTO.getContentText(), submissionAddDTO.getCoverUrl(), submissionAddDTO.getVideoUrl(), submissionAddDTO.getMediaItems());
		syncSubmissionArticle(submission, user);
		newsSubmissionMapper.insert(submission);
	}

	@Override
	@Transactional
	public void updateMine(Long userId, Long submissionId, SubmissionUpdateDTO submissionUpdateDTO) {
		User user = requireUser(userId);
		NewsSubmission submission = requireSubmission(submissionId);
		if (!submission.getUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot update other user's submission");
		}
		applySubmission(submission, userId, submissionUpdateDTO.getCategoryId(), submissionUpdateDTO.getTitle(), submissionUpdateDTO.getSummary(),
			submissionUpdateDTO.getTags(), submissionUpdateDTO.getContentText(), submissionUpdateDTO.getCoverUrl(), submissionUpdateDTO.getVideoUrl(), submissionUpdateDTO.getMediaItems());
		syncSubmissionArticle(submission, user);
		newsSubmissionMapper.updateById(submission);
	}

	@Override
	@Transactional
	public void deleteMine(Long userId, Long submissionId) {
		NewsSubmission submission = requireSubmission(submissionId);
		if (!submission.getUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot delete other user's submission");
		}
		if (submission.getArticleId() != null) {
			articleContentMapper.deleteById(submission.getArticleId());
			articleMapper.deleteById(submission.getArticleId());
		}
		newsSubmissionMapper.deleteById(submissionId);
	}

	@Override
	public PageResult<SubmissionVO> pageMine(Long userId, Long pageNum, Long pageSize) {
		Page<NewsSubmission> page = new Page<>(pageNum, pageSize);
		Page<NewsSubmission> result = newsSubmissionMapper.selectPage(page, new LambdaQueryWrapper<NewsSubmission>()
			.eq(NewsSubmission::getUserId, userId)
			.orderByDesc(NewsSubmission::getCreatedAt));
		List<Long> categoryIds = result.getRecords().stream().map(NewsSubmission::getCategoryId).distinct().toList();
		Map<Long, Category> categoryMap = categoryIds.isEmpty()
			? Map.of()
			: categoryMapper.selectBatchIds(categoryIds).stream().collect(Collectors.toMap(Category::getId, Function.identity()));
		List<SubmissionVO> records = result.getRecords().stream().map(item -> toVO(item, categoryMap.get(item.getCategoryId()))).toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	private SubmissionVO toVO(NewsSubmission submission, Category category) {
		return SubmissionVO.builder()
			.id(submission.getId())
			.categoryId(submission.getCategoryId())
			.categoryName(category != null ? category.getName() : null)
			.title(submission.getTitle())
			.summary(submission.getSummary())
			.tags(submission.getTags())
			.contentText(submission.getContentText())
			.coverUrl(submission.getCoverUrl())
			.videoUrl(submission.getVideoUrl())
			.mediaItems(parseMediaItems(submission.getMediaJson()))
			.status(submission.getStatus())
			.auditRemark(submission.getAuditRemark())
			.createdAt(submission.getCreatedAt())
			.updatedAt(submission.getUpdatedAt())
			.build();
	}

	private void applySubmission(NewsSubmission submission,
			Long userId,
			Long categoryId,
			String title,
			String summary,
			String tags,
			String contentText,
			String coverUrl,
			String videoUrl,
			List<MediaItemDTO> mediaItems) {
		requireCategory(categoryId);
		submission.setCategoryId(categoryId);
		submission.setUserId(userId);
		submission.setTitle(title.trim());
		submission.setSummary(buildSummary(summary, contentText));
		submission.setTags(normalizeTags(tags));
		submission.setContentText(contentText.trim());
		submission.setCoverUrl(resolveCoverUrl(coverUrl, mediaItems));
		submission.setVideoUrl(resolveVideoUrl(videoUrl, mediaItems));
		submission.setMediaJson(toMediaJson(mediaItems));
		submission.setStatus(STATUS_PUBLISHED);
		submission.setAuditRemark(null);
	}

	private void syncSubmissionArticle(NewsSubmission submission, User user) {
		Article article = submission.getArticleId() == null ? new Article() : articleMapper.selectById(submission.getArticleId());
		if (article == null) {
			article = new Article();
			article.setViewCount(0L);
			article.setFavoriteCount(0L);
			article.setLikeCount(0L);
			article.setShareCount(0L);
			article.setCommentCount(0L);
		}
		article.setCategoryId(submission.getCategoryId());
		article.setTitle(submission.getTitle());
		article.setSummary(submission.getSummary());
		article.setTags(submission.getTags());
		article.setCoverType(StringUtils.hasText(submission.getCoverUrl()) ? ARTICLE_COVER_SINGLE : ARTICLE_COVER_NONE);
		article.setCoverUrl(submission.getCoverUrl());
		article.setAuthorName(resolveSubmissionAuthorName(user));
		article.setSourceName("用户投稿");
		article.setContentType(ARTICLE_CONTENT_RICH_TEXT);
		article.setStatus(STATUS_PUBLISHED);
		article.setIsTop(0);
		article.setIsHot(0);
		if (article.getPublishTime() == null) {
			article.setPublishTime(submission.getCreatedAt() != null ? submission.getCreatedAt() : LocalDateTime.now());
		}
		if (article.getId() == null) {
			articleMapper.insert(article);
			submission.setArticleId(article.getId());
		} else {
			articleMapper.updateById(article);
		}

		ArticleContent content = articleContentMapper.selectById(article.getId());
		if (content == null) {
			content = new ArticleContent();
			content.setArticleId(article.getId());
		}
		content.setContentHtml(null);
		content.setContentText(submission.getContentText());
		content.setVideoUrl(submission.getVideoUrl());
		content.setAttachmentsJson(submission.getMediaJson());
		if (content.getCreatedAt() == null) {
			articleContentMapper.insert(content);
		} else {
			articleContentMapper.updateById(content);
		}
	}

	private String resolveSubmissionAuthorName(User user) {
		if (user == null || !StringUtils.hasText(user.getNickname())) {
			return "投稿用户";
		}
		return user.getNickname().trim();
	}

	private String buildSummary(String summary, String contentText) {
		if (StringUtils.hasText(summary)) {
			return summary.trim();
		}
		String normalizedText = contentText.trim();
		return normalizedText.length() <= 120 ? normalizedText : normalizedText.substring(0, 120);
	}

	private String resolveCoverUrl(String coverUrl, List<MediaItemDTO> mediaItems) {
		if (StringUtils.hasText(coverUrl)) {
			return coverUrl.trim();
		}
		return firstMediaUrl(mediaItems, "image");
	}

	private String resolveVideoUrl(String videoUrl, List<MediaItemDTO> mediaItems) {
		if (StringUtils.hasText(videoUrl)) {
			return videoUrl.trim();
		}
		return firstMediaUrl(mediaItems, "video");
	}

	private String firstMediaUrl(List<MediaItemDTO> mediaItems, String targetType) {
		if (mediaItems == null || mediaItems.isEmpty()) {
			return null;
		}
		return mediaItems.stream()
			.filter(item -> item != null && StringUtils.hasText(item.getType()) && targetType.equalsIgnoreCase(item.getType()))
			.map(MediaItemDTO::getUrl)
			.filter(StringUtils::hasText)
			.findFirst()
			.orElse(null);
	}

	private String toMediaJson(List<MediaItemDTO> mediaItems) {
		if (mediaItems == null || mediaItems.isEmpty()) {
			return null;
		}
		if (mediaItems.size() > 9) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "submission media count cannot exceed 9");
		}
		List<MediaItemVO> normalized = mediaItems.stream().map(item -> {
			if (item == null || !StringUtils.hasText(item.getType()) || !StringUtils.hasText(item.getUrl())) {
				throw new BusinessException(ResultCode.BAD_REQUEST, "submission media item is invalid");
			}
			String type = item.getType().trim().toLowerCase();
			if (!"image".equals(type) && !"video".equals(type)) {
				throw new BusinessException(ResultCode.BAD_REQUEST, "submission media type must be image or video");
			}
			return MediaItemVO.builder().type(type).url(item.getUrl().trim()).build();
		}).toList();
		try {
			return objectMapper.writeValueAsString(normalized);
		} catch (IOException exception) {
			throw new BusinessException(ResultCode.SERVER_ERROR, "submission media serialization failed");
		}
	}

	private List<MediaItemVO> parseMediaItems(String mediaJson) {
		if (!StringUtils.hasText(mediaJson)) {
			return List.of();
		}
		try {
			return objectMapper.readValue(mediaJson, new TypeReference<List<MediaItemVO>>() {
			});
		} catch (IOException exception) {
			return List.of();
		}
	}

	private Category requireCategory(Long categoryId) {
		Category category = categoryMapper.selectById(categoryId);
		if (category == null) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "category does not exist");
		}
		return category;
	}

	private User requireUser(Long userId) {
		User user = userMapper.selectById(userId);
		if (user == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "user not found");
		}
		return user;
	}

	private String normalizeTags(String rawTags) {
		if (!StringUtils.hasText(rawTags)) {
			return null;
		}
		List<String> normalized = java.util.Arrays.stream(rawTags.split("[,，\\n\\r\\t]+")).map(String::trim)
			.filter(StringUtils::hasText)
			.distinct()
			.limit(8)
			.toList();
		return normalized.isEmpty() ? null : String.join(",", normalized);
	}

	private NewsSubmission requireSubmission(Long submissionId) {
		NewsSubmission submission = newsSubmissionMapper.selectById(submissionId);
		if (submission == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "submission not found");
		}
		return submission;
	}
}