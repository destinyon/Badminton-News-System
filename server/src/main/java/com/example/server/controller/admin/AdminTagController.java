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
import com.example.server.dto.TagAddDTO;
import com.example.server.dto.TagStatusDTO;
import com.example.server.dto.TagUpdateDTO;
import com.example.server.service.TagService;
import com.example.server.vo.TagVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/tags")
public class AdminTagController {

	private final TagService tagService;

	public AdminTagController(TagService tagService) {
		this.tagService = tagService;
	}

	@GetMapping
	public Result<List<TagVO>> list() {
		return Result.success(tagService.listAll());
	}

	@PostMapping
	public Result<Void> create(@Valid @RequestBody TagAddDTO tagAddDTO) {
		tagService.create(tagAddDTO);
		return Result.success();
	}

	@PutMapping("/{id}")
	public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TagUpdateDTO tagUpdateDTO) {
		tagService.update(id, tagUpdateDTO);
		return Result.success();
	}

	@PutMapping("/{id}/status")
	public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody TagStatusDTO tagStatusDTO) {
		tagService.updateStatus(id, tagStatusDTO.getStatus());
		return Result.success();
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@PathVariable Long id) {
		tagService.delete(id);
		return Result.success();
	}
}
