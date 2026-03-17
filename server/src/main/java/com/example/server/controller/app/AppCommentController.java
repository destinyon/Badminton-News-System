package com.example.server.controller.app;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.CommentAddDTO;
import com.example.server.dto.CommentQueryDTO;
import com.example.server.dto.CommentReplyDTO;
import com.example.server.dto.CommentUpdateDTO;
import com.example.server.service.CommentService;
import com.example.server.vo.CommentVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/comments")
public class AppCommentController {

	private final CommentService commentService;

	public AppCommentController(CommentService commentService) {
		this.commentService = commentService;
	}

	@GetMapping
	public Result<PageResult<CommentVO>> list(CommentQueryDTO commentQueryDTO,
			@RequestHeader(value = "X-User-Id", required = false) Long userId) {
		return Result.success(commentService.pageByArticle(commentQueryDTO, userId));
	}

	@GetMapping("/{id}/like")
	public Result<Boolean> liked(@RequestHeader(value = "X-User-Id", required = false) Long userId, @PathVariable Long id) {
		return Result.success(commentService.hasLiked(userId, id));
	}

	@PostMapping("/{id}/like")
	public Result<Long> like(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return Result.success(commentService.like(userId, id));
	}

	@DeleteMapping("/{id}/like")
	public Result<Long> unlike(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return Result.success(commentService.unlike(userId, id));
	}

	@PostMapping
	public Result<Void> create(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody CommentAddDTO commentAddDTO) {
		commentService.create(userId, commentAddDTO);
		return Result.success();
	}

	@PostMapping("/reply")
	public Result<Void> reply(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody CommentReplyDTO commentReplyDTO) {
		commentService.reply(userId, commentReplyDTO);
		return Result.success();
	}

	@PutMapping("/{id}")
	public Result<Void> update(@RequestHeader("X-User-Id") Long userId,
			@PathVariable Long id,
			@Valid @RequestBody CommentUpdateDTO commentUpdateDTO) {
		commentService.updateMine(userId, id, commentUpdateDTO);
		return Result.success();
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		commentService.deleteMine(userId, id);
		return Result.success();
	}

	@GetMapping("/my")
	public Result<PageResult<CommentVO>> myComments(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "10") Long pageSize) {
		return Result.success(commentService.pageMine(userId, pageNum, pageSize));
	}
}