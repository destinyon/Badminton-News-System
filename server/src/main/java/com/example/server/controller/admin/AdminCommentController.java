package com.example.server.controller.admin;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.CommentAuditDTO;
import com.example.server.dto.CommentQueryDTO;
import com.example.server.service.CommentService;
import com.example.server.vo.CommentVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/comments")
public class AdminCommentController {

	private final CommentService commentService;

	public AdminCommentController(CommentService commentService) {
		this.commentService = commentService;
	}

	@GetMapping
	public Result<PageResult<CommentVO>> page(CommentQueryDTO commentQueryDTO) {
		return Result.success(commentService.pageForAdmin(commentQueryDTO));
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@PathVariable Long id) {
		commentService.deleteByAdmin(id);
		return Result.success();
	}

	@PutMapping("/{id}/audit")
	public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody CommentAuditDTO commentAuditDTO) {
		commentService.audit(id, commentAuditDTO.getStatus());
		return Result.success();
	}
}