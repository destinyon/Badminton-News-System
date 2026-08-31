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
import com.example.server.dto.SubmissionAddDTO;
import com.example.server.dto.SubmissionUpdateDTO;
import com.example.server.service.ArticleService;
import com.example.server.vo.SubmissionVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/submissions")
public class AppSubmissionController {

	private final ArticleService articleService;

	public AppSubmissionController(ArticleService articleService) {
		this.articleService = articleService;
	}

	@PostMapping
	public Result<Void> create(@RequestHeader("X-User-Id") Long userId,
			@Valid @RequestBody SubmissionAddDTO submissionAddDTO) {
		articleService.createSubmission(userId, submissionAddDTO);
		return Result.success();
	}

	@PutMapping("/{id}")
	public Result<Void> update(@RequestHeader("X-User-Id") Long userId,
			@PathVariable Long id,
			@Valid @RequestBody SubmissionUpdateDTO submissionUpdateDTO) {
		articleService.updateMySubmission(userId, id, submissionUpdateDTO);
		return Result.success();
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		articleService.deleteMySubmission(userId, id);
		return Result.success();
	}

	@GetMapping("/my")
	public Result<PageResult<SubmissionVO>> mySubmissions(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "10") Long pageSize) {
		return Result.success(articleService.pageMySubmissions(userId, pageNum, pageSize));
	}
}