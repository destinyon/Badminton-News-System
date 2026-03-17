package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.common.RedisKeyConstants;
import com.example.server.common.ResultCode;
import com.example.server.dto.BannerAddDTO;
import com.example.server.dto.BannerUpdateDTO;
import com.example.server.entity.Banner;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.BannerMapper;
import com.example.server.service.BannerService;
import com.example.server.vo.BannerVO;

@Service
public class BannerServiceImpl implements BannerService {

	private final BannerMapper bannerMapper;
	private final StringRedisTemplate stringRedisTemplate;

	public BannerServiceImpl(BannerMapper bannerMapper, StringRedisTemplate stringRedisTemplate) {
		this.bannerMapper = bannerMapper;
		this.stringRedisTemplate = stringRedisTemplate;
	}

	@Override
	public List<BannerVO> listAll() {
		return bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
			.orderByAsc(Banner::getSortNo, Banner::getId))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	public List<BannerVO> listEnabledForHome() {
		LocalDateTime now = LocalDateTime.now();
		return bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
			.eq(Banner::getStatus, 1)
			.and(wrapper -> wrapper.isNull(Banner::getStartTime).or().le(Banner::getStartTime, now))
			.and(wrapper -> wrapper.isNull(Banner::getEndTime).or().ge(Banner::getEndTime, now))
			.orderByAsc(Banner::getSortNo, Banner::getId))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	@Transactional
	public void create(BannerAddDTO bannerAddDTO) {
		Banner banner = new Banner();
		applyBanner(banner, bannerAddDTO.getTitle(), bannerAddDTO.getImageUrl(), bannerAddDTO.getTargetType(),
			bannerAddDTO.getTargetValue(), bannerAddDTO.getSortNo(), bannerAddDTO.getStatus(),
			bannerAddDTO.getStartTime(), bannerAddDTO.getEndTime());
		bannerMapper.insert(banner);
		clearCache();
	}

	@Override
	@Transactional
	public void update(Long id, BannerUpdateDTO bannerUpdateDTO) {
		Banner banner = requireBanner(id);
		applyBanner(banner, bannerUpdateDTO.getTitle(), bannerUpdateDTO.getImageUrl(), bannerUpdateDTO.getTargetType(),
			bannerUpdateDTO.getTargetValue(), bannerUpdateDTO.getSortNo(), bannerUpdateDTO.getStatus(),
			bannerUpdateDTO.getStartTime(), bannerUpdateDTO.getEndTime());
		bannerMapper.updateById(banner);
		clearCache();
	}

	@Override
	@Transactional
	public void updateStatus(Long id, Integer status) {
		Banner banner = requireBanner(id);
		banner.setStatus(status);
		bannerMapper.updateById(banner);
		clearCache();
	}

	@Override
	@Transactional
	public void delete(Long id) {
		requireBanner(id);
		bannerMapper.deleteById(id);
		clearCache();
	}

	private Banner requireBanner(Long id) {
		Banner banner = bannerMapper.selectById(id);
		if (banner == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "banner not found");
		}
		return banner;
	}

	private void applyBanner(Banner banner,
			String title,
			String imageUrl,
			String targetType,
			String targetValue,
			Integer sortNo,
			Integer status,
			LocalDateTime startTime,
			LocalDateTime endTime) {
		banner.setTitle(title);
		banner.setImageUrl(imageUrl);
		banner.setTargetType(targetType);
		banner.setTargetValue(targetValue);
		banner.setSortNo(sortNo);
		banner.setStatus(status);
		banner.setStartTime(startTime);
		banner.setEndTime(endTime);
	}

	private BannerVO toVO(Banner banner) {
		return BannerVO.builder()
			.id(banner.getId())
			.title(banner.getTitle())
			.imageUrl(banner.getImageUrl())
			.targetType(banner.getTargetType())
			.targetValue(banner.getTargetValue())
			.sortNo(banner.getSortNo())
			.status(banner.getStatus())
			.startTime(banner.getStartTime())
			.endTime(banner.getEndTime())
			.build();
	}

	private void clearCache() {
		stringRedisTemplate.delete(RedisKeyConstants.HOME_BANNER);
	}
}