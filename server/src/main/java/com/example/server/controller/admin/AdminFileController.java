package com.example.server.controller.admin;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.server.common.PageResult;
import com.example.server.common.Result;
import com.example.server.service.FileService;
import com.example.server.vo.UploadFileVO;

@RestController
@RequestMapping("/api/admin/files")
public class AdminFileController {

	private final FileService fileService;

	public AdminFileController(FileService fileService) {
		this.fileService = fileService;
	}

	@PostMapping("/upload-image")
	public Result<UploadFileVO> uploadImage(@RequestParam("file") MultipartFile file) {
		return Result.success(fileService.uploadImage(file));
	}

	@PostMapping("/upload-video")
	public Result<UploadFileVO> uploadVideo(@RequestParam("file") MultipartFile file) {
		return Result.success(fileService.uploadVideo(file));
	}

	@GetMapping
	public Result<PageResult<UploadFileVO>> page(@RequestParam(defaultValue = "1") Long pageNum,
			@RequestParam(defaultValue = "10") Long pageSize) {
		return Result.success(fileService.pageFiles(pageNum, pageSize));
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@PathVariable Long id) {
		fileService.delete(id);
		return Result.success();
	}
}