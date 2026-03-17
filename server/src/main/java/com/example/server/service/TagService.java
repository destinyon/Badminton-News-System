package com.example.server.service;

import java.util.List;

import com.example.server.dto.TagAddDTO;
import com.example.server.dto.TagUpdateDTO;
import com.example.server.vo.TagVO;

public interface TagService {

	List<TagVO> listAll();

	List<TagVO> listEnabled();

	void create(TagAddDTO tagAddDTO);

	void update(Long id, TagUpdateDTO tagUpdateDTO);

	void updateStatus(Long id, Integer status);

	void delete(Long id);
}
