package com.example.server.controller.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.ArticleQueryDTO;
import com.example.server.service.ArticleService;
import com.example.server.vo.ArticleDetailVO;
import com.example.server.vo.ArticleListVO;

@RestController
@RequestMapping("/api/app/articles")
public class AppArticleController {

	private final ArticleService articleService;

	public AppArticleController(ArticleService articleService) {
		this.articleService = articleService;
	}

	@GetMapping("/by-category")
	public Result<PageResult<ArticleListVO>> byCategory(ArticleQueryDTO articleQueryDTO) {
		return Result.success(articleService.pagePublishedArticles(articleQueryDTO));
	}

	@GetMapping("/search")
	public Result<PageResult<ArticleListVO>> search(ArticleQueryDTO articleQueryDTO) {
		return Result.success(articleService.pagePublishedArticles(articleQueryDTO));
	}

	@GetMapping("/{id}")
	public Result<ArticleDetailVO> detail(@PathVariable Long id,
			@RequestHeader(value = "X-User-Id", required = false) Long userId) {
		return Result.success(articleService.getPublishedDetail(id, userId));
	}

	@PostMapping("/{id}/view")
	public Result<Void> view(@PathVariable Long id) {
		articleService.recordView(id);
		return Result.success();
	}

	@PostMapping("/{id}/share")
	public Result<Long> share(@PathVariable Long id) {
		return Result.success(articleService.recordShare(id));
	}

	@PostMapping("/{id}/like")
	public Result<Long> like(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId) {
		return Result.success(articleService.like(id, userId));
	}

	@DeleteMapping("/{id}/like")
	public Result<Long> unlike(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId) {
		return Result.success(articleService.unlike(id, userId));
	}

	@GetMapping("/{id}/like")
	public Result<Boolean> liked(@PathVariable Long id, @RequestHeader(value = "X-User-Id", required = false) Long userId) {
		return Result.success(articleService.hasLiked(id, userId));
	}
}