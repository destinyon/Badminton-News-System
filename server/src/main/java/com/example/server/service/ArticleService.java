package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.dto.ArticleAddDTO;
import com.example.server.dto.ArticleQueryDTO;
import com.example.server.dto.ArticleUpdateDTO;
import com.example.server.vo.ArticleDetailVO;
import com.example.server.vo.ArticleListVO;

public interface ArticleService {

	PageResult<ArticleListVO> pageQuery(ArticleQueryDTO articleQueryDTO);

	PageResult<ArticleListVO> pagePublishedArticles(ArticleQueryDTO articleQueryDTO);

	java.util.List<ArticleListVO> listHotArticles(int limit);

	java.util.List<ArticleListVO> listLatestArticles(int limit);

	ArticleDetailVO getDetail(Long id);

	ArticleDetailVO getDetail(Long id, Long currentUserId);

	ArticleDetailVO getPublishedDetail(Long id);

	ArticleDetailVO getPublishedDetail(Long id, Long currentUserId);

	void recordView(Long id);

	long recordShare(Long id);

	long like(Long articleId, Long userId);

	long unlike(Long articleId, Long userId);

	boolean hasLiked(Long articleId, Long userId);

	void create(ArticleAddDTO articleAddDTO);

	void update(Long id, ArticleUpdateDTO articleUpdateDTO);

	void delete(Long id);

	void publish(Long id);

	void offline(Long id);

	void top(Long id);

	void untop(Long id);
}