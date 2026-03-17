package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.dto.SubmissionAddDTO;
import com.example.server.dto.SubmissionUpdateDTO;
import com.example.server.vo.SubmissionVO;

public interface SubmissionService {

	void create(Long userId, SubmissionAddDTO submissionAddDTO);

	void updateMine(Long userId, Long submissionId, SubmissionUpdateDTO submissionUpdateDTO);

	void deleteMine(Long userId, Long submissionId);

	PageResult<SubmissionVO> pageMine(Long userId, Long pageNum, Long pageSize);
}