package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.vo.FavoriteVO;

public interface FavoriteService {

	void create(Long userId, Long articleId);

	void delete(Long userId, Long articleId);

	boolean isFavorited(Long userId, Long articleId);

	PageResult<FavoriteVO> pageMine(Long userId, Long pageNum, Long pageSize);
}