package com.example.server.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.entity.Article;
import com.example.server.entity.Banner;
import com.example.server.entity.Comment;
import com.example.server.entity.User;
import com.example.server.mapper.ArticleMapper;
import com.example.server.mapper.BannerMapper;
import com.example.server.mapper.CommentMapper;
import com.example.server.mapper.UserMapper;
import com.example.server.service.DashboardService;
import com.example.server.vo.DashboardOverviewVO;
import com.example.server.vo.TrendVO;

@Service
public class DashboardServiceImpl implements DashboardService {

	private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

	private final ArticleMapper articleMapper;
	private final CommentMapper commentMapper;
	private final UserMapper userMapper;
	private final BannerMapper bannerMapper;

	public DashboardServiceImpl(ArticleMapper articleMapper,
			CommentMapper commentMapper,
			UserMapper userMapper,
			BannerMapper bannerMapper) {
		this.articleMapper = articleMapper;
		this.commentMapper = commentMapper;
		this.userMapper = userMapper;
		this.bannerMapper = bannerMapper;
	}

	@Override
	public DashboardOverviewVO getOverview() {
		long articleCount = articleMapper.selectCount(null);
		long publishedArticleCount = articleMapper.selectCount(new LambdaQueryWrapper<Article>().eq(Article::getStatus, 1));
		long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>().eq(Comment::getStatus, 1));
		long userCount = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getStatus, 1));
		long bannerCount = bannerMapper.selectCount(new LambdaQueryWrapper<Banner>().eq(Banner::getStatus, 1));
		return DashboardOverviewVO.builder()
			.articleCount(articleCount)
			.publishedArticleCount(publishedArticleCount)
			.commentCount(commentCount)
			.userCount(userCount)
			.bannerCount(bannerCount)
			.build();
	}

	@Override
	public List<TrendVO> getArticleTrend() {
		LocalDate today = LocalDate.now();
		LocalDate startDate = today.minusDays(6);
		Map<LocalDate, Long> trendMap = new LinkedHashMap<>();
		for (int i = 0; i < 7; i++) {
			trendMap.put(startDate.plusDays(i), 0L);
		}

		List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
			.eq(Article::getStatus, 1)
			.ge(Article::getPublishTime, startDate.atStartOfDay())
			.le(Article::getPublishTime, LocalDateTime.of(today, java.time.LocalTime.MAX)));

		for (Article article : articles) {
			if (article.getPublishTime() != null) {
				LocalDate day = article.getPublishTime().toLocalDate();
				trendMap.computeIfPresent(day, (key, value) -> value + 1);
			}
		}

		return trendMap.entrySet().stream()
			.map(entry -> new TrendVO(entry.getKey().format(FORMATTER), entry.getValue()))
			.toList();
	}
}