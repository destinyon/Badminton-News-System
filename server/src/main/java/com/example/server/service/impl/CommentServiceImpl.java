package com.example.server.service.impl;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
import com.example.server.dto.CommentAddDTO;
import com.example.server.dto.CommentQueryDTO;
import com.example.server.dto.CommentReplyDTO;
import com.example.server.dto.CommentUpdateDTO;
import com.example.server.dto.MediaItemDTO;
import com.example.server.mq.dto.UserNotifyMessageDTO;
import com.example.server.entity.Article;
import com.example.server.entity.Comment;
import com.example.server.entity.CommentLike;
import com.example.server.entity.User;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.CommentMapper;
import com.example.server.mapper.CommentLikeMapper;
import com.example.server.mapper.UserMapper;
import com.example.server.service.CommentService;
import com.example.server.mq.service.MqProducer;
import com.example.server.vo.CommentVO;
import com.example.server.vo.MediaItemVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class CommentServiceImpl implements CommentService {

	private final CommentMapper commentMapper;
	private final CommentLikeMapper commentLikeMapper;
	private final UserMapper userMapper;
	private final ArticleMapper articleMapper;
	private final ObjectMapper objectMapper;
	private final MqProducer mqProducer;

	public CommentServiceImpl(CommentMapper commentMapper,
			CommentLikeMapper commentLikeMapper,
			UserMapper userMapper,
			ArticleMapper articleMapper,
			ObjectMapper objectMapper,
			MqProducer mqProducer) {
		this.commentMapper = commentMapper;
		this.commentLikeMapper = commentLikeMapper;
		this.userMapper = userMapper;
		this.articleMapper = articleMapper;
		this.objectMapper = objectMapper;
		this.mqProducer = mqProducer;
	}

	@Override
	public PageResult<CommentVO> pageByArticle(CommentQueryDTO commentQueryDTO, Long currentUserId) {
		Page<Comment> page = new Page<>(commentQueryDTO.getPageNum(), commentQueryDTO.getPageSize());
		LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<Comment>()
			.eq(Comment::getArticleId, commentQueryDTO.getArticleId())
			.eq(Comment::getStatus, 1);
		String sortBy = StringUtils.hasText(commentQueryDTO.getSortBy())
			? commentQueryDTO.getSortBy().trim().toLowerCase()
			: "latest";
		if ("earliest".equals(sortBy)) {
			wrapper.orderByAsc(Comment::getCreatedAt, Comment::getId);
		} else if ("hottest".equals(sortBy)) {
			wrapper.orderByDesc(Comment::getLikeCount, Comment::getCreatedAt, Comment::getId);
		} else {
			wrapper.orderByDesc(Comment::getCreatedAt, Comment::getId);
		}
		Page<Comment> result = commentMapper.selectPage(page, wrapper);
		return toPageResult(result, currentUserId);
	}

	@Override
	public PageResult<CommentVO> pageMine(Long userId, Long pageNum, Long pageSize) {
		Page<Comment> page = new Page<>(pageNum, pageSize);
		Page<Comment> result = commentMapper.selectPage(page, new LambdaQueryWrapper<Comment>()
			.eq(Comment::getUserId, userId)
			.orderByDesc(Comment::getCreatedAt));
		return toPageResult(result, userId);
	}

	@Override
	public PageResult<CommentVO> pageForAdmin(CommentQueryDTO commentQueryDTO) {
		Page<Comment> page = new Page<>(commentQueryDTO.getPageNum(), commentQueryDTO.getPageSize());
		Page<Comment> result = commentMapper.selectPage(page, new LambdaQueryWrapper<Comment>()
			.eq(commentQueryDTO.getArticleId() != null, Comment::getArticleId, commentQueryDTO.getArticleId())
			.eq(commentQueryDTO.getUserId() != null, Comment::getUserId, commentQueryDTO.getUserId())
			.eq(commentQueryDTO.getStatus() != null, Comment::getStatus, commentQueryDTO.getStatus())
			.orderByDesc(Comment::getCreatedAt));
		return toPageResult(result, null);
	}

	@Override
	@Transactional
	public void create(Long userId, CommentAddDTO commentAddDTO) {
		requireUser(userId);
		Article article = requireArticle(commentAddDTO.getArticleId());
		Comment comment = new Comment();
		comment.setArticleId(commentAddDTO.getArticleId());
		comment.setUserId(userId);
		comment.setParentId(0L);
		comment.setRootId(0L);
		comment.setContent(commentAddDTO.getContent());
		comment.setMediaJson(toMediaJson(commentAddDTO.getMediaItems()));
		comment.setLikeCount(0L);
		comment.setStatus(1);
		commentMapper.insert(comment);
		article.setCommentCount((article.getCommentCount() == null ? 0L : article.getCommentCount()) + 1);
		articleMapper.updateById(article);
		if (article.getAuthorUserId() != null && !article.getAuthorUserId().equals(userId)) {
			mqProducer.sendNotify(UserNotifyMessageDTO.builder()
				.bizType("article_comment")
				.receiverUserId(article.getAuthorUserId())
				.actorUserId(userId)
				.articleId(article.getId())
				.commentId(comment.getId())
				.title("文章收到新评论")
				.content("你的文章《" + article.getTitle() + "》有新评论")
				.createdTime(LocalDateTime.now())
				.build());
		}
	}

	@Override
	@Transactional
	public void reply(Long userId, CommentReplyDTO commentReplyDTO) {
		requireUser(userId);
		Comment parent = requireComment(commentReplyDTO.getParentId());
		Article article = requireArticle(commentReplyDTO.getArticleId());
		Comment comment = new Comment();
		comment.setArticleId(commentReplyDTO.getArticleId());
		comment.setUserId(userId);
		comment.setParentId(parent.getId());
		comment.setRootId(commentReplyDTO.getRootId());
		comment.setReplyUserId(parent.getUserId());
		comment.setContent(commentReplyDTO.getContent());
		comment.setMediaJson(toMediaJson(commentReplyDTO.getMediaItems()));
		comment.setLikeCount(0L);
		comment.setStatus(1);
		commentMapper.insert(comment);
		article.setCommentCount((article.getCommentCount() == null ? 0L : article.getCommentCount()) + 1);
		articleMapper.updateById(article);
		if (parent.getUserId() != null && !parent.getUserId().equals(userId)) {
			mqProducer.sendNotify(UserNotifyMessageDTO.builder()
				.bizType("comment_reply")
				.receiverUserId(parent.getUserId())
				.actorUserId(userId)
				.articleId(article.getId())
				.commentId(comment.getId())
				.title("你收到了评论回复")
				.content("你在《" + article.getTitle() + "》下的评论有新回复")
				.createdTime(LocalDateTime.now())
				.build());
		}
	}

	@Override
	@Transactional
	public void updateMine(Long userId, Long commentId, CommentUpdateDTO commentUpdateDTO) {
		Comment comment = requireComment(commentId);
		if (!comment.getUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot update other user's comment");
		}
		comment.setContent(commentUpdateDTO.getContent().trim());
		comment.setMediaJson(toMediaJson(commentUpdateDTO.getMediaItems()));
		commentMapper.updateById(comment);
	}

	@Override
	@Transactional
	public void deleteMine(Long userId, Long commentId) {
		Comment comment = requireComment(commentId);
		if (!comment.getUserId().equals(userId)) {
			throw new BusinessException(ResultCode.FORBIDDEN, "cannot delete other user's comment");
		}
		deleteCommentAndRefreshCount(comment);
	}

	@Override
	@Transactional
	public void deleteByAdmin(Long commentId) {
		Comment comment = requireComment(commentId);
		deleteCommentAndRefreshCount(comment);
	}

	private void deleteCommentAndRefreshCount(Comment comment) {
		Article article = requireArticle(comment.getArticleId());
		List<Long> idsToDelete = collectDeleteIds(comment);
		idsToDelete.forEach(commentMapper::deleteById);
		long current = article.getCommentCount() == null ? 0L : article.getCommentCount();
		article.setCommentCount(Math.max(0L, current - idsToDelete.size()));
		articleMapper.updateById(article);
	}

	private List<Long> collectDeleteIds(Comment comment) {
		if (comment.getParentId() != null && comment.getParentId() > 0) {
			return List.of(comment.getId());
		}
		List<Long> ids = new ArrayList<>();
		ids.add(comment.getId());
		List<Comment> replies = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
			.eq(Comment::getRootId, comment.getId()));
		replies.stream()
			.map(Comment::getId)
			.filter(replyId -> !replyId.equals(comment.getId()))
			.forEach(ids::add);
		return ids;
	}

	@Override
	@Transactional
	public void audit(Long commentId, Integer status) {
		Comment comment = requireComment(commentId);
		comment.setStatus(status);
		commentMapper.updateById(comment);
	}

	@Override
	@Transactional
	public long like(Long userId, Long commentId) {
		requireUser(userId);
		Comment comment = requireComment(commentId);
		CommentLike existing = commentLikeMapper.selectOne(new LambdaQueryWrapper<CommentLike>()
			.eq(CommentLike::getUserId, userId)
			.eq(CommentLike::getCommentId, commentId)
			.last("limit 1"));
		if (existing != null) {
			return comment.getLikeCount() == null ? 0L : comment.getLikeCount();
		}
		CommentLike commentLike = new CommentLike();
		commentLike.setUserId(userId);
		commentLike.setCommentId(commentId);
		commentLikeMapper.insert(commentLike);
		comment.setLikeCount((comment.getLikeCount() == null ? 0L : comment.getLikeCount()) + 1);
		commentMapper.updateById(comment);
		if (comment.getUserId() != null && !comment.getUserId().equals(userId)) {
			Article article = articleMapper.selectById(comment.getArticleId());
			mqProducer.sendNotify(UserNotifyMessageDTO.builder()
				.bizType("comment_like")
				.receiverUserId(comment.getUserId())
				.actorUserId(userId)
				.articleId(comment.getArticleId())
				.commentId(comment.getId())
				.title("评论收到新点赞")
				.content("你在《" + (article != null ? article.getTitle() : "文章") + "》下的评论被点赞了")
				.createdTime(LocalDateTime.now())
				.build());
		}
		return comment.getLikeCount();
	}

	@Override
	@Transactional
	public long unlike(Long userId, Long commentId) {
		Comment comment = requireComment(commentId);
		CommentLike existing = commentLikeMapper.selectOne(new LambdaQueryWrapper<CommentLike>()
			.eq(CommentLike::getUserId, userId)
			.eq(CommentLike::getCommentId, commentId)
			.last("limit 1"));
		if (existing == null) {
			return comment.getLikeCount() == null ? 0L : comment.getLikeCount();
		}
		commentLikeMapper.deleteById(existing.getId());
		comment.setLikeCount(Math.max(0L, (comment.getLikeCount() == null ? 0L : comment.getLikeCount()) - 1));
		commentMapper.updateById(comment);
		return comment.getLikeCount();
	}

	@Override
	public boolean hasLiked(Long userId, Long commentId) {
		if (userId == null) {
			return false;
		}
		return commentLikeMapper.selectCount(new LambdaQueryWrapper<CommentLike>()
			.eq(CommentLike::getUserId, userId)
			.eq(CommentLike::getCommentId, commentId)) > 0;
	}

	private Comment requireComment(Long commentId) {
		Comment comment = commentMapper.selectById(commentId);
		if (comment == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "comment not found");
		}
		return comment;
	}

	private Article requireArticle(Long articleId) {
		Article article = articleMapper.selectById(articleId);
		if (article == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "article not found");
		}
		return article;
	}

	private User requireUser(Long userId) {
		User user = userMapper.selectById(userId);
		if (user == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "user not found");
		}
		return user;
	}

	private PageResult<CommentVO> toPageResult(Page<Comment> page, Long currentUserId) {
		List<Long> userIds = page.getRecords().stream().map(Comment::getUserId).distinct().toList();
		List<Long> articleIds = page.getRecords().stream().map(Comment::getArticleId).distinct().toList();
		List<Long> commentIds = page.getRecords().stream().map(Comment::getId).toList();
		List<Long> parentIds = page.getRecords().stream()
			.map(Comment::getParentId)
			.filter(parentId -> parentId != null && parentId > 0)
			.distinct()
			.toList();
		Map<Long, Article> articleMap = articleIds.isEmpty()
			? Map.of()
			: articleMapper.selectBatchIds(articleIds).stream().collect(Collectors.toMap(Article::getId, Function.identity()));
		Map<Long, Comment> parentCommentMap = parentIds.isEmpty()
			? Map.of()
			: commentMapper.selectBatchIds(parentIds).stream().collect(Collectors.toMap(Comment::getId, Function.identity()));
		List<Long> replyToUserIds = parentCommentMap.values().stream().map(Comment::getUserId).distinct().toList();
		Map<Long, User> userMap = userIds.isEmpty()
			? Map.of()
			: userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));
		Map<Long, User> replyToUserMap = replyToUserIds.isEmpty()
			? Map.of()
			: userMapper.selectBatchIds(replyToUserIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));
		Map<Long, Boolean> likedMap = (currentUserId == null || commentIds.isEmpty())
			? Map.of()
			: commentLikeMapper.selectList(new LambdaQueryWrapper<CommentLike>()
				.eq(CommentLike::getUserId, currentUserId)
				.in(CommentLike::getCommentId, commentIds)).stream()
				.collect(Collectors.toMap(CommentLike::getCommentId, item -> Boolean.TRUE));
		List<CommentVO> records = page.getRecords().stream()
			.map(comment -> toVO(comment,
				userMap.get(comment.getUserId()),
				articleMap.get(comment.getArticleId()),
				parentCommentMap.get(comment.getParentId()),
				replyToUserMap,
				Boolean.TRUE.equals(likedMap.get(comment.getId()))))
			.toList();
		return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), records);
	}

	private CommentVO toVO(Comment comment,
			User user,
			Article article,
			Comment parentComment,
			Map<Long, User> replyToUserMap,
			boolean liked) {
		User replyToUser = parentComment == null ? null : replyToUserMap.get(parentComment.getUserId());
		return CommentVO.builder()
			.id(comment.getId())
			.articleId(comment.getArticleId())
			.userId(comment.getUserId())
			.userNickname(user != null ? user.getNickname() : null)
			.userAvatar(user != null ? user.getAvatar() : null)
			.articleTitle(article != null ? article.getTitle() : null)
			.parentId(comment.getParentId())
			.rootId(comment.getRootId())
			.replyToUserId(replyToUser != null ? replyToUser.getId() : null)
			.replyToUserNickname(replyToUser != null ? replyToUser.getNickname() : null)
			.content(comment.getContent())
			.mediaItems(parseMediaItems(comment.getMediaJson()))
			.likeCount(comment.getLikeCount())
			.liked(liked)
			.status(comment.getStatus())
			.createdAt(comment.getCreatedAt())
			.updatedAt(comment.getUpdatedAt())
			.build();
	}

	private String toMediaJson(List<MediaItemDTO> mediaItems) {
		if (mediaItems == null || mediaItems.isEmpty()) {
			return null;
		}
		if (mediaItems.size() > 9) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "comment media count cannot exceed 9");
		}
		List<MediaItemVO> normalized = mediaItems.stream().map(item -> {
			if (item == null || !StringUtils.hasText(item.getType()) || !StringUtils.hasText(item.getUrl())) {
				throw new BusinessException(ResultCode.BAD_REQUEST, "comment media item is invalid");
			}
			String type = item.getType().trim().toLowerCase();
			if (!"image".equals(type) && !"video".equals(type)) {
				throw new BusinessException(ResultCode.BAD_REQUEST, "comment media type must be image or video");
			}
			return MediaItemVO.builder().type(type).url(item.getUrl().trim()).build();
		}).toList();
		try {
			return objectMapper.writeValueAsString(normalized);
		} catch (IOException exception) {
			throw new BusinessException(ResultCode.SERVER_ERROR, "comment media serialization failed");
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
}