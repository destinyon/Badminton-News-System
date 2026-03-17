package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.dto.OperationLogQueryDTO;
import com.example.server.entity.OperationLog;
import com.example.server.vo.OperationLogVO;

public interface LogService {

	void record(OperationLog operationLog);

	PageResult<OperationLogVO> pageLogs(OperationLogQueryDTO operationLogQueryDTO);

	OperationLogVO getDetail(Long id);
}