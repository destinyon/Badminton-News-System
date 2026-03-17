package com.example.server.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.server.common.PageResult;
import com.example.server.common.ResultCode;
import com.example.server.dto.UserProfileUpdateDTO;
import com.example.server.dto.UserQueryDTO;
import com.example.server.dto.WxLoginDTO;
import com.example.server.entity.User;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.UserMapper;
import com.example.server.service.UserService;
import com.example.server.vo.UserAdminVO;
import com.example.server.vo.UserProfileVO;

@Service
public class UserServiceImpl implements UserService {

	private final UserMapper userMapper;

	public UserServiceImpl(UserMapper userMapper) {
		this.userMapper = userMapper;
	}

	@Override
	@Transactional
	public UserProfileVO loginOrRegister(WxLoginDTO wxLoginDTO) {
		User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
			.eq(User::getOpenid, wxLoginDTO.getOpenid())
			.last("limit 1"));
		if (user == null) {
			user = new User();
			user.setOpenid(wxLoginDTO.getOpenid());
			user.setNickname(wxLoginDTO.getNickname());
			user.setAvatar(wxLoginDTO.getAvatar());
			user.setStatus(1);
			user.setLastLoginTime(LocalDateTime.now());
			userMapper.insert(user);
		} else {
			if (isBlank(user.getNickname())) {
				user.setNickname(wxLoginDTO.getNickname());
			}
			if (isBlank(user.getAvatar())) {
				user.setAvatar(wxLoginDTO.getAvatar());
			}
			user.setLastLoginTime(LocalDateTime.now());
			userMapper.updateById(user);
		}
		return toVO(user);
	}

	@Override
	public UserProfileVO getProfile(Long userId) {
		return toVO(requireUser(userId));
	}

	@Override
	@Transactional
	public void updateProfile(Long userId, UserProfileUpdateDTO userProfileUpdateDTO) {
		User user = requireUser(userId);
		user.setNickname(trimToNull(userProfileUpdateDTO.getNickname()));
		user.setAvatar(trimToNull(userProfileUpdateDTO.getAvatar()));
		user.setPhone(trimToNull(userProfileUpdateDTO.getPhone()));
		user.setGender(trimToNull(userProfileUpdateDTO.getGender()));
		user.setAge(userProfileUpdateDTO.getAge());
		user.setPlayYears(userProfileUpdateDTO.getPlayYears());
		user.setHometown(trimToNull(userProfileUpdateDTO.getHometown()));
		userMapper.updateById(user);
	}

	@Override
	public PageResult<UserAdminVO> pageForAdmin(UserQueryDTO userQueryDTO) {
		Page<User> page = new Page<>(userQueryDTO.getPageNum(), userQueryDTO.getPageSize());
		LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
			.eq(userQueryDTO.getStatus() != null, User::getStatus, userQueryDTO.getStatus())
			.orderByDesc(User::getCreatedAt, User::getId);

		if (StringUtils.hasText(userQueryDTO.getKeyword())) {
			String keyword = userQueryDTO.getKeyword().trim();
			wrapper.and(query -> query
				.like(User::getNickname, keyword)
				.or()
				.like(User::getOpenid, keyword)
				.or()
				.like(User::getPhone, keyword));
		}

		Page<User> result = userMapper.selectPage(page, wrapper);
		return new PageResult<>(
			result.getTotal(),
			result.getCurrent(),
			result.getSize(),
			result.getRecords().stream().map(this::toAdminVO).toList());
	}

	private User requireUser(Long userId) {
		User user = userMapper.selectById(userId);
		if (user == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "user not found");
		}
		if (user.getStatus() == null || user.getStatus() != 1) {
			throw new BusinessException(ResultCode.FORBIDDEN, "user is disabled");
		}
		return user;
	}

	private UserProfileVO toVO(User user) {
		return UserProfileVO.builder()
			.id(user.getId())
			.openid(user.getOpenid())
			.nickname(user.getNickname())
			.avatar(user.getAvatar())
			.phone(user.getPhone())
			.gender(user.getGender())
			.age(user.getAge())
			.playYears(user.getPlayYears())
			.hometown(user.getHometown())
			.status(user.getStatus())
			.build();
	}

	private UserAdminVO toAdminVO(User user) {
		return UserAdminVO.builder()
			.id(user.getId())
			.openid(user.getOpenid())
			.nickname(user.getNickname())
			.avatar(user.getAvatar())
			.phone(user.getPhone())
			.gender(user.getGender())
			.age(user.getAge())
			.playYears(user.getPlayYears())
			.hometown(user.getHometown())
			.status(user.getStatus())
			.lastLoginTime(user.getLastLoginTime())
			.createdAt(user.getCreatedAt())
			.build();
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}