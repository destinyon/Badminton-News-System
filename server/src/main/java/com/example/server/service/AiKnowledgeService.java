package com.example.server.service;

import java.util.List;

import com.example.server.vo.AiKnowledgeHitVO;

public interface AiKnowledgeService {

	void rebuildFromPublishedArticles();

	List<AiKnowledgeHitVO> retrieveTopK(String query, int topK);
}
