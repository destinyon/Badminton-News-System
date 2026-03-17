package com.example.server.service;

import java.util.List;

import com.example.server.dto.CategoryAddDTO;
import com.example.server.dto.CategoryUpdateDTO;
import com.example.server.vo.CategoryVO;

public interface CategoryService {

	List<CategoryVO> listAll();

	List<CategoryVO> listEnabled();

	void create(CategoryAddDTO categoryAddDTO);

	void update(Long id, CategoryUpdateDTO categoryUpdateDTO);

	void updateStatus(Long id, Integer status);

	void delete(Long id);
}