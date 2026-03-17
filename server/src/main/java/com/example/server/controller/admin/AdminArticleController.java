package com.example.server.controller.admin;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.ArticleAddDTO;
import com.example.server.dto.ArticleQueryDTO;
import com.example.server.dto.ArticleUpdateDTO;
import com.example.server.service.ArticleService;
import com.example.server.vo.ArticleDetailVO;
import com.example.server.vo.ArticleListVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/articles")
public class AdminArticleController {

	private final ArticleService articleService;

	public AdminArticleController(ArticleService articleService) {
		this.articleService = articleService;
	}

	@GetMapping
	public Result<PageResult<ArticleListVO>> pageQuery(ArticleQueryDTO articleQueryDTO) {
		return Result.success(articleService.pageQuery(articleQueryDTO));
	}

	@GetMapping("/{id}")
	public Result<ArticleDetailVO> detail(@PathVariable Long id) {
		return Result.success(articleService.getDetail(id));
	}

	@PostMapping
	public Result<Void> create(@Valid @RequestBody ArticleAddDTO articleAddDTO) {
		articleService.create(articleAddDTO);
		return Result.success();
	}

	@PutMapping("/{id}")
	public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ArticleUpdateDTO articleUpdateDTO) {
		articleService.update(id, articleUpdateDTO);
		return Result.success();
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@PathVariable Long id) {
		articleService.delete(id);
		return Result.success();
	}

	@PutMapping("/{id}/publish")
	public Result<Void> publish(@PathVariable Long id) {
		articleService.publish(id);
		return Result.success();
	}

	@PutMapping("/{id}/offline")
	public Result<Void> offline(@PathVariable Long id) {
		articleService.offline(id);
		return Result.success();
	}

	@PutMapping("/{id}/top")
	public Result<Void> top(@PathVariable Long id) {
		articleService.top(id);
		return Result.success();
	}

	@PutMapping("/{id}/untop")
	public Result<Void> untop(@PathVariable Long id) {
		articleService.untop(id);
		return Result.success();
	}
}