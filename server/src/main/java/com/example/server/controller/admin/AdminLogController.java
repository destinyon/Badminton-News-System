package com.example.server.controller.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.dto.OperationLogQueryDTO;
import com.example.server.service.LogService;
import com.example.server.vo.OperationLogVO;

@RestController
@RequestMapping("/api/admin/logs")
public class AdminLogController {

	private final LogService logService;

	public AdminLogController(LogService logService) {
		this.logService = logService;
	}

	@GetMapping
	public Result<PageResult<OperationLogVO>> page(OperationLogQueryDTO operationLogQueryDTO) {
		return Result.success(logService.pageLogs(operationLogQueryDTO));
	}

	@GetMapping("/{id}")
	public Result<OperationLogVO> detail(@PathVariable Long id) {
		return Result.success(logService.getDetail(id));
	}
}