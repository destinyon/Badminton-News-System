package com.example.server.service.impl;

import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.common.RedisKeyConstants;
import com.example.server.common.ResultCode;
import com.example.server.dto.CategoryAddDTO;
import com.example.server.dto.CategoryUpdateDTO;
import com.example.server.entity.Category;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.CategoryMapper;
import com.example.server.service.CategoryService;
import com.example.server.vo.CategoryVO;

@Service
public class CategoryServiceImpl implements CategoryService {

	private final CategoryMapper categoryMapper;
	private final StringRedisTemplate stringRedisTemplate;

	public CategoryServiceImpl(CategoryMapper categoryMapper, StringRedisTemplate stringRedisTemplate) {
		this.categoryMapper = categoryMapper;
		this.stringRedisTemplate = stringRedisTemplate;
	}

	@Override
	public List<CategoryVO> listAll() {
		return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
			.orderByAsc(Category::getSortNo, Category::getId))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	public List<CategoryVO> listEnabled() {
		return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
			.eq(Category::getStatus, 1)
			.orderByAsc(Category::getSortNo, Category::getId))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	@Transactional
	public void create(CategoryAddDTO categoryAddDTO) {
		ensureCodeUnique(categoryAddDTO.getCode(), null);
		Category category = new Category();
		category.setName(categoryAddDTO.getName());
		category.setCode(categoryAddDTO.getCode());
		category.setSortNo(categoryAddDTO.getSortNo());
		category.setStatus(categoryAddDTO.getStatus());
		categoryMapper.insert(category);
		clearCache();
	}

	@Override
	@Transactional
	public void update(Long id, CategoryUpdateDTO categoryUpdateDTO) {
		Category category = requireCategory(id);
		ensureCodeUnique(categoryUpdateDTO.getCode(), id);
		category.setName(categoryUpdateDTO.getName());
		category.setCode(categoryUpdateDTO.getCode());
		category.setSortNo(categoryUpdateDTO.getSortNo());
		category.setStatus(categoryUpdateDTO.getStatus());
		categoryMapper.updateById(category);
		clearCache();
	}

	@Override
	@Transactional
	public void updateStatus(Long id, Integer status) {
		Category category = requireCategory(id);
		category.setStatus(status);
		categoryMapper.updateById(category);
		clearCache();
	}

	@Override
	@Transactional
	public void delete(Long id) {
		requireCategory(id);
		categoryMapper.deleteById(id);
		clearCache();
	}

	private Category requireCategory(Long id) {
		Category category = categoryMapper.selectById(id);
		if (category == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "category not found");
		}
		return category;
	}

	private void ensureCodeUnique(String code, Long excludeId) {
		Category existing = categoryMapper.selectOne(new LambdaQueryWrapper<Category>()
			.eq(Category::getCode, code)
			.ne(excludeId != null, Category::getId, excludeId)
			.last("limit 1"));
		if (existing != null) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "category code already exists");
		}
	}

	private CategoryVO toVO(Category category) {
		return CategoryVO.builder()
			.id(category.getId())
			.name(category.getName())
			.code(category.getCode())
			.sortNo(category.getSortNo())
			.status(category.getStatus())
			.build();
	}

	private void clearCache() {
		stringRedisTemplate.delete(RedisKeyConstants.CATEGORY_LIST);
	}
}