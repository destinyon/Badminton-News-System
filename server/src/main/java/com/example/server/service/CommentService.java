package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.dto.CommentAddDTO;
import com.example.server.dto.CommentQueryDTO;
import com.example.server.dto.CommentReplyDTO;
import com.example.server.dto.CommentUpdateDTO;
import com.example.server.vo.CommentVO;

public interface CommentService {

	PageResult<CommentVO> pageByArticle(CommentQueryDTO commentQueryDTO, Long currentUserId);

	PageResult<CommentVO> pageMine(Long userId, Long pageNum, Long pageSize);

	PageResult<CommentVO> pageForAdmin(CommentQueryDTO commentQueryDTO);

	void create(Long userId, CommentAddDTO commentAddDTO);

	void reply(Long userId, CommentReplyDTO commentReplyDTO);

	void updateMine(Long userId, Long commentId, CommentUpdateDTO commentUpdateDTO);

	void deleteMine(Long userId, Long commentId);

	void deleteByAdmin(Long commentId);

	void audit(Long commentId, Integer status);

	long like(Long userId, Long commentId);

	long unlike(Long userId, Long commentId);

	boolean hasLiked(Long userId, Long commentId);
}