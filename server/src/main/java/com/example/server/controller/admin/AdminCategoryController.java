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
import com.example.server.dto.CategoryAddDTO;
import com.example.server.dto.CategoryStatusDTO;
import com.example.server.dto.CategoryUpdateDTO;
import com.example.server.service.CategoryService;
import com.example.server.vo.CategoryVO;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {

	private final CategoryService categoryService;

	public AdminCategoryController(CategoryService categoryService) {
		this.categoryService = categoryService;
	}

	@GetMapping
	public Result<List<CategoryVO>> list() {
		return Result.success(categoryService.listAll());
	}

	@PostMapping
	public Result<Void> create(@Valid @RequestBody CategoryAddDTO categoryAddDTO) {
		categoryService.create(categoryAddDTO);
		return Result.success();
	}

	@PutMapping("/{id}")
	public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CategoryUpdateDTO categoryUpdateDTO) {
		categoryService.update(id, categoryUpdateDTO);
		return Result.success();
	}

	@PutMapping("/{id}/status")
	public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody CategoryStatusDTO categoryStatusDTO) {
		categoryService.updateStatus(id, categoryStatusDTO.getStatus());
		return Result.success();
	}

	@DeleteMapping("/{id}")
	public Result<Void> delete(@PathVariable Long id) {
		categoryService.delete(id);
		return Result.success();
	}
}