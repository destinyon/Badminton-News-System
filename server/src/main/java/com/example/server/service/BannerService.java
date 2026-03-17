package com.example.server.service;

import java.util.List;

import com.example.server.dto.BannerAddDTO;
import com.example.server.dto.BannerUpdateDTO;
import com.example.server.vo.BannerVO;

public interface BannerService {

	List<BannerVO> listAll();

	List<BannerVO> listEnabledForHome();

	void create(BannerAddDTO bannerAddDTO);

	void update(Long id, BannerUpdateDTO bannerUpdateDTO);

	void updateStatus(Long id, Integer status);

	void delete(Long id);
}