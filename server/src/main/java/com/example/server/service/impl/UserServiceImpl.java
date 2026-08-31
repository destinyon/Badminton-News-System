package com.example.server.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
import com.example.server.entity.UserProfile;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.UserMapper;
import com.example.server.mapper.UserProfileMapper;
import com.example.server.service.UserService;
import com.example.server.vo.UserAdminVO;
import com.example.server.vo.UserProfileVO;

@Service
public class UserServiceImpl implements UserService {

	private final UserMapper userMapper;
	private final UserProfileMapper userProfileMapper;

	public UserServiceImpl(UserMapper userMapper, UserProfileMapper userProfileMapper) {
		this.userMapper = userMapper;
		this.userProfileMapper = userProfileMapper;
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
			user.setRole("USER");
			user.setStatus(1);
			user.setLastLoginTime(LocalDateTime.now());
			userMapper.insert(user);
		} else {
			user.setLastLoginTime(LocalDateTime.now());
			userMapper.updateById(user);
		}

		UserProfile profile = ensureUserProfile(user.getId(), wxLoginDTO.getNickname(), wxLoginDTO.getAvatar());
		return toVO(user, profile);
	}

	@Override
	public UserProfileVO getProfile(Long userId) {
		User user = requireUser(userId);
		UserProfile profile = ensureUserProfile(userId, null, null);
		return toVO(user, profile);
	}

	@Override
	@Transactional
	public void updateProfile(Long userId, UserProfileUpdateDTO userProfileUpdateDTO) {
		User user = requireUser(userId);
		user.setPhone(trimToNull(userProfileUpdateDTO.getPhone()));
		userMapper.updateById(user);

		UserProfile profile = ensureUserProfile(userId, null, null);
		profile.setNickname(trimToNull(userProfileUpdateDTO.getNickname()));
		profile.setAvatar(trimToNull(userProfileUpdateDTO.getAvatar()));
		profile.setGender(trimToNull(userProfileUpdateDTO.getGender()));
		profile.setAge(userProfileUpdateDTO.getAge());
		profile.setPlayYears(userProfileUpdateDTO.getPlayYears());
		profile.setHometown(trimToNull(userProfileUpdateDTO.getHometown()));
		userProfileMapper.updateById(profile);
	}

	private UserProfile ensureUserProfile(Long userId, String nickname, String avatar) {
		UserProfile profile = userProfileMapper.selectOne(new LambdaQueryWrapper<UserProfile>()
			.eq(UserProfile::getUserId, userId)
			.last("limit 1"));
		if (profile == null) {
			profile = new UserProfile();
			profile.setUserId(userId);
			profile.setNickname(isBlank(nickname) ? "球友" + userId : nickname.trim());
			profile.setAvatar(trimToNull(avatar));
			userProfileMapper.insert(profile);
			return profile;
		}
		boolean changed = false;
		if (isBlank(profile.getNickname()) && !isBlank(nickname)) {
			profile.setNickname(nickname.trim());
			changed = true;
		}
		if (isBlank(profile.getAvatar()) && !isBlank(avatar)) {
			profile.setAvatar(avatar.trim());
			changed = true;
		}
		if (changed) {
			userProfileMapper.updateById(profile);
		}
		return profile;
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
				.like(User::getOpenid, keyword)
				.or()
				.like(User::getPhone, keyword));
		}

		Page<User> result = userMapper.selectPage(page, wrapper);
		Map<Long, UserProfile> profileMap = loadProfileMap(result.getRecords().stream().map(User::getId).toList());
		return new PageResult<>(
			result.getTotal(),
			result.getCurrent(),
			result.getSize(),
			result.getRecords().stream().map(user -> toAdminVO(user, profileMap.get(user.getId()))).toList());
	}

	private Map<Long, UserProfile> loadProfileMap(List<Long> userIds) {
		if (userIds == null || userIds.isEmpty()) {
			return Map.of();
		}
		return userProfileMapper.selectList(new LambdaQueryWrapper<UserProfile>()
			.in(UserProfile::getUserId, userIds))
			.stream()
			.collect(Collectors.toMap(UserProfile::getUserId, Function.identity(), (left, right) -> left));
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

	private UserProfileVO toVO(User user, UserProfile profile) {
		return UserProfileVO.builder()
			.id(user.getId())
			.openid(user.getOpenid())
			.nickname(profile != null ? profile.getNickname() : null)
			.avatar(profile != null ? profile.getAvatar() : null)
			.phone(user.getPhone())
			.gender(profile != null ? profile.getGender() : null)
			.age(profile != null ? profile.getAge() : null)
			.playYears(profile != null ? profile.getPlayYears() : null)
			.hometown(profile != null ? profile.getHometown() : null)
			.status(user.getStatus())
			.build();
	}

	private UserAdminVO toAdminVO(User user, UserProfile profile) {
		return UserAdminVO.builder()
			.id(user.getId())
			.openid(user.getOpenid())
			.nickname(profile != null ? profile.getNickname() : null)
			.avatar(profile != null ? profile.getAvatar() : null)
			.phone(user.getPhone())
			.gender(profile != null ? profile.getGender() : null)
			.age(profile != null ? profile.getAge() : null)
			.playYears(profile != null ? profile.getPlayYears() : null)
			.hometown(profile != null ? profile.getHometown() : null)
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