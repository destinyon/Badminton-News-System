package com.example.server.controller.app;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.FavoriteAddDTO;
import com.example.server.service.FavoriteService;
import com.example.server.vo.FavoriteVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/app/favorites")
public class AppFavoriteController {

	private final FavoriteService favoriteService;

	public AppFavoriteController(FavoriteService favoriteService) {
		this.favoriteService = favoriteService;
	}

	@PostMapping
	public Result<Void> create(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody FavoriteAddDTO favoriteAddDTO) {
		favoriteService.create(userId, favoriteAddDTO.getArticleId());
		return Result.success();
	}

	@DeleteMapping("/{articleId}")
	public Result<Void> delete(@RequestHeader("X-User-Id") Long userId, @org.springframework.web.bind.annotation.PathVariable Long articleId) {
		favoriteService.delete(userId, articleId);
		return Result.success();
	}

	@GetMapping("/my")
	public Result<PageResult<FavoriteVO>> myFavorites(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "10") Long pageSize) {
		return Result.success(favoriteService.pageMine(userId, pageNum, pageSize));
	}

	@GetMapping("/check")
	public Result<Boolean> check(@RequestHeader("X-User-Id") Long userId, @RequestParam Long articleId) {
		return Result.success(favoriteService.isFavorited(userId, articleId));
	}
}