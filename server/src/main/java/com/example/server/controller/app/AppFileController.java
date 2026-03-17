package com.example.server.controller.app;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.server.common.Result;
import com.example.server.service.FileService;
import com.example.server.vo.UploadFileVO;

@RestController
@RequestMapping("/api/app/files")
public class AppFileController {

	private final FileService fileService;

	public AppFileController(FileService fileService) {
		this.fileService = fileService;
	}

	@PostMapping("/upload-image")
	public Result<UploadFileVO> uploadImage(@RequestHeader("X-User-Id") Long userId,
			@RequestParam("file") MultipartFile file) {
		return Result.success(fileService.uploadImage(file, userId));
	}

	@PostMapping("/upload-video")
	public Result<UploadFileVO> uploadVideo(@RequestHeader("X-User-Id") Long userId,
			@RequestParam("file") MultipartFile file) {
		return Result.success(fileService.uploadVideo(file, userId));
	}
}