package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.dto.ArticleAddDTO;
import com.example.server.dto.ArticleQueryDTO;
import com.example.server.dto.ArticleUpdateDTO;
import com.example.server.dto.SubmissionAddDTO;
import com.example.server.dto.SubmissionUpdateDTO;
import com.example.server.vo.ArticleDetailVO;
import com.example.server.vo.ArticleListVO;
import com.example.server.vo.SubmissionVO;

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

	void createSubmission(Long userId, SubmissionAddDTO submissionAddDTO);

	void updateMySubmission(Long userId, Long submissionId, SubmissionUpdateDTO submissionUpdateDTO);

	void deleteMySubmission(Long userId, Long submissionId);

	PageResult<SubmissionVO> pageMySubmissions(Long userId, Long pageNum, Long pageSize);
}