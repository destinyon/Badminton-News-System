package com.example.server.vo;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CommentVO {

	private final Long id;
	private final Long articleId;
	private final Long userId;
	private final String userNickname;
	private final String userAvatar;
	private final String articleTitle;
	private final Long parentId;
	private final Long rootId;
	private final Long replyToUserId;
	private final String replyToUserNickname;
	private final String content;
	private final List<MediaItemVO> mediaItems;
	private final Long likeCount;
	private final Boolean liked;
	private final Integer status;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;
}