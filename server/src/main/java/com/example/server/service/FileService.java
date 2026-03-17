package com.example.server.service;

import org.springframework.web.multipart.MultipartFile;

import com.example.server.common.PageResult;
import com.example.server.vo.UploadFileVO;

public interface FileService {

	UploadFileVO uploadImage(MultipartFile file);

	UploadFileVO uploadImage(MultipartFile file, Long uploaderId);

	UploadFileVO uploadVideo(MultipartFile file);

	UploadFileVO uploadVideo(MultipartFile file, Long uploaderId);

	PageResult<UploadFileVO> pageFiles(Long pageNum, Long pageSize);

	void delete(Long id);
}