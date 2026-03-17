package com.example.server.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.ResultCode;
import com.example.server.config.FileStorageProperties;
import com.example.server.entity.UploadFile;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.UploadFileMapper;
import com.example.server.service.FileService;
import com.example.server.vo.UploadFileVO;

@Service
public class FileServiceImpl implements FileService {

	private final UploadFileMapper uploadFileMapper;
	private final FileStorageProperties fileStorageProperties;

	public FileServiceImpl(UploadFileMapper uploadFileMapper, FileStorageProperties fileStorageProperties) {
		this.uploadFileMapper = uploadFileMapper;
		this.fileStorageProperties = fileStorageProperties;
	}

	@Override
	@Transactional
	public UploadFileVO uploadImage(MultipartFile file) {
		return uploadImage(file, null);
	}

	@Override
	@Transactional
	public UploadFileVO uploadImage(MultipartFile file, Long uploaderId) {
		return upload(file, "image", List.of("jpg", "jpeg", "png", "gif", "webp"), uploaderId);
	}

	@Override
	@Transactional
	public UploadFileVO uploadVideo(MultipartFile file) {
		return uploadVideo(file, null);
	}

	@Override
	@Transactional
	public UploadFileVO uploadVideo(MultipartFile file, Long uploaderId) {
		return upload(file, "video", List.of("mp4", "mov", "avi", "mkv"), uploaderId);
	}

	@Override
	public PageResult<UploadFileVO> pageFiles(Long pageNum, Long pageSize) {
		Page<UploadFile> page = new Page<>(pageNum, pageSize);
		Page<UploadFile> result = uploadFileMapper.selectPage(page, null);
		List<UploadFileVO> records = result.getRecords().stream().map(this::toVO).toList();
		return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		UploadFile uploadFile = uploadFileMapper.selectById(id);
		if (uploadFile == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "uploaded file not found");
		}
		uploadFileMapper.deleteById(id);
	}

	private UploadFileVO upload(MultipartFile file, String bizType, List<String> allowedExtensions, Long uploaderId) {
		if (file == null || file.isEmpty()) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "file cannot be empty");
		}
		String originalFilename = file.getOriginalFilename();
		String extension = StringUtils.getFilenameExtension(originalFilename);
		if (!StringUtils.hasText(extension) || allowedExtensions.stream().noneMatch(item -> item.equalsIgnoreCase(extension))) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "unsupported file type");
		}

		String normalizedExtension = extension.toLowerCase();
		String fileUrl = "oss".equalsIgnoreCase(fileStorageProperties.getStorageType())
			? uploadToOss(file, bizType, normalizedExtension)
			: uploadToLocal(file, bizType, normalizedExtension);
		UploadFile uploadFile = new UploadFile();
		uploadFile.setBizType(bizType);
		uploadFile.setFileName(originalFilename);
		uploadFile.setFileUrl(fileUrl);
		uploadFile.setFileType(file.getContentType());
		uploadFile.setFileSize(file.getSize());
		uploadFile.setUploaderId(uploaderId);
		uploadFileMapper.insert(uploadFile);
		return toVO(uploadFile);
	}

	private String uploadToLocal(MultipartFile file, String bizType, String extension) {
		Path uploadDir = Paths.get(fileStorageProperties.getUploadDir(), bizType).toAbsolutePath().normalize();
		try {
			Files.createDirectories(uploadDir);
			String fileName = UUID.randomUUID() + "." + extension;
			Path targetPath = uploadDir.resolve(fileName);
			Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

			String basePath = fileStorageProperties.getAccessPath();
			if (!basePath.endsWith("/")) {
				basePath = basePath + "/";
			}
			String fileUrl = basePath + bizType + "/" + fileName;
			return fileUrl;
		} catch (IOException exception) {
			throw new BusinessException(ResultCode.SERVER_ERROR, "file upload failed");
		}
	}

	private String uploadToOss(MultipartFile file, String bizType, String extension) {
		if (!StringUtils.hasText(fileStorageProperties.getOssEndpoint())
				|| !StringUtils.hasText(fileStorageProperties.getOssBucket())
				|| !StringUtils.hasText(fileStorageProperties.getOssAccessKeyId())
				|| !StringUtils.hasText(fileStorageProperties.getOssAccessKeySecret())) {
			throw new BusinessException(ResultCode.SERVER_ERROR, "OSS configuration is incomplete");
		}
		String objectKey = bizType + "/" + UUID.randomUUID() + "." + extension;
		OSS ossClient = new OSSClientBuilder().build(
			fileStorageProperties.getOssEndpoint(),
			fileStorageProperties.getOssAccessKeyId(),
			fileStorageProperties.getOssAccessKeySecret());
		try (InputStream inputStream = file.getInputStream()) {
			ObjectMetadata metadata = new ObjectMetadata();
			metadata.setContentLength(file.getSize());
			metadata.setContentType(file.getContentType());
			ossClient.putObject(fileStorageProperties.getOssBucket(), objectKey, inputStream, metadata);
			return buildOssFileUrl(objectKey);
		} catch (Exception exception) {
			throw new BusinessException(ResultCode.SERVER_ERROR, "file upload failed");
		} finally {
			ossClient.shutdown();
		}
	}

	private String buildOssFileUrl(String objectKey) {
		String publicBaseUrl = fileStorageProperties.getOssPublicBaseUrl();
		if (StringUtils.hasText(publicBaseUrl)) {
			String normalized = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
			return normalized + "/" + objectKey;
		}
		String endpoint = fileStorageProperties.getOssEndpoint();
		String protocolEndpoint = endpoint.startsWith("http://") || endpoint.startsWith("https://")
			? endpoint
			: "https://" + endpoint;
		return protocolEndpoint.replaceFirst("https?://", "https://" + fileStorageProperties.getOssBucket() + ".") + "/" + objectKey;
	}

	private UploadFileVO toVO(UploadFile uploadFile) {
		return UploadFileVO.builder()
			.id(uploadFile.getId())
			.bizType(uploadFile.getBizType())
			.fileName(uploadFile.getFileName())
			.fileUrl(uploadFile.getFileUrl())
			.fileType(uploadFile.getFileType())
			.fileSize(uploadFile.getFileSize())
			.createdAt(uploadFile.getCreatedAt())
			.build();
	}
}