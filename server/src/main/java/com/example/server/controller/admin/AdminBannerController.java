package com.example.server.controller.admin;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.common.Result;
import com.example.server.dto.BannerAddDTO;
import com.example.server.dto.BannerStatusDTO;
import com.example.server.dto.BannerUpdateDTO;
import com.example.server.service.BannerService;
import com.example.server.vo.BannerVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/banners")
public class AdminBannerController {

	private final BannerService bannerService;

	public AdminBannerController(BannerService bannerService) {
		this.bannerService = bannerService;
	}

	@GetMapping
	public Result<List<BannerVO>> list() {
		return Result.success(bannerService.listAll());
	}

	@PostMapping
	public Result<Void> create(@Valid @RequestBody BannerAddDTO bannerAddDTO) {
		bannerService.create(bannerAddDTO);
		return Result.success();
	}

	@PutMapping("/{id}")
	public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BannerUpdateDTO bannerUpdateDTO) {
		bannerService.update(id, bannerUpdateDTO);
		return Result.success();
	}

	@PutMapping("/{id}/status")
	public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody BannerStatusDTO bannerStatusDTO) {
		bannerService.updateStatus(id, bannerStatusDTO.getStatus());
		return Result.success();
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@PathVariable Long id) {
		bannerService.delete(id);
		return Result.success();
	}
}