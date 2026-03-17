package com.example.server.controller.app;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.service.ArticleService;
import com.example.server.service.BannerService;
import com.example.server.service.CategoryService;
import com.example.server.vo.ArticleListVO;
import com.example.server.vo.BannerVO;
import com.example.server.vo.CategoryVO;

@RestController
@RequestMapping("/api/app/home")
public class AppHomeController {

	private final BannerService bannerService;
	private final CategoryService categoryService;
	private final ArticleService articleService;

	public AppHomeController(BannerService bannerService, CategoryService categoryService, ArticleService articleService) {
		this.bannerService = bannerService;
		this.categoryService = categoryService;
		this.articleService = articleService;
	}

	@GetMapping("/banners")
	public Result<List<BannerVO>> banners() {
		return Result.success(bannerService.listEnabledForHome());
	}

	@GetMapping("/categories")
	public Result<List<CategoryVO>> categories() {
		return Result.success(categoryService.listEnabled());
	}

	@GetMapping("/hot-articles")
	public Result<List<ArticleListVO>> hotArticles(@RequestParam(defaultValue = "3") int limit) {
		return Result.success(articleService.listHotArticles(limit));
	}

	@GetMapping("/latest-articles")
	public Result<List<ArticleListVO>> latestArticles(@RequestParam(defaultValue = "10") int limit) {
		return Result.success(articleService.listLatestArticles(limit));
	}
}