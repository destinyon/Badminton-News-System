package com.example.server.service;

import java.util.List;

import com.example.server.vo.DashboardOverviewVO;
import com.example.server.vo.TrendVO;

public interface DashboardService {

	DashboardOverviewVO getOverview();

	List<TrendVO> getArticleTrend();
}