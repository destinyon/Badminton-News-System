package com.example.server.controller.admin;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.service.DashboardService;
import com.example.server.vo.DashboardOverviewVO;
import com.example.server.vo.TrendVO;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

	private final DashboardService dashboardService;

	public AdminDashboardController(DashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@GetMapping("/overview")
	public Result<DashboardOverviewVO> overview() {
		return Result.success(dashboardService.getOverview());
	}

	@GetMapping("/article-trend")
	public Result<List<TrendVO>> articleTrend() {
		return Result.success(dashboardService.getArticleTrend());
	}
}