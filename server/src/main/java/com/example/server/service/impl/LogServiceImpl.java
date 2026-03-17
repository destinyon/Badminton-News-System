package com.example.server.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.ResultCode;
import com.example.server.dto.OperationLogQueryDTO;
import com.example.server.entity.OperationLog;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.OperationLogMapper;
import com.example.server.service.LogService;
import com.example.server.vo.OperationLogVO;

@Service
public class LogServiceImpl implements LogService {

	private final OperationLogMapper operationLogMapper;

	public LogServiceImpl(OperationLogMapper operationLogMapper) {
		this.operationLogMapper = operationLogMapper;
	}

	@Override
	public void record(OperationLog operationLog) {
		operationLogMapper.insert(operationLog);
	}

	@Override
	public PageResult<OperationLogVO> pageLogs(OperationLogQueryDTO operationLogQueryDTO) {
		Page<OperationLog> page = new Page<>(operationLogQueryDTO.getPageNum(), operationLogQueryDTO.getPageSize());
		Page<OperationLog> result = operationLogMapper.selectPage(page, new LambdaQueryWrapper<OperationLog>()
			.eq(org.springframework.util.StringUtils.hasText(operationLogQueryDTO.getModuleName()), OperationLog::getModuleName,
				operationLogQueryDTO.getModuleName())
			.eq(org.springframework.util.StringUtils.hasText(operationLogQueryDTO.getOperationType()), OperationLog::getOperationType,
				operationLogQueryDTO.getOperationType())
			.orderByDesc(OperationLog::getCreatedAt));
		List<OperationLogVO> records = result.getRecords().stream().map(this::toVO).toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	public OperationLogVO getDetail(Long id) {
		OperationLog operationLog = operationLogMapper.selectById(id);
		if (operationLog == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "operation log not found");
		}
		return toVO(operationLog);
	}

	private OperationLogVO toVO(OperationLog operationLog) {
		return OperationLogVO.builder()
			.id(operationLog.getId())
			.adminId(operationLog.getAdminId())
			.moduleName(operationLog.getModuleName())
			.operationType(operationLog.getOperationType())
			.requestUri(operationLog.getRequestUri())
			.requestMethod(operationLog.getRequestMethod())
			.ipAddress(operationLog.getIpAddress())
			.resultCode(operationLog.getResultCode())
			.createdAt(operationLog.getCreatedAt())
			.build();
	}
}