package com.example.server.service;

import com.example.server.dto.UserProfileUpdateDTO;
import com.example.server.dto.UserQueryDTO;
import com.example.server.dto.WxLoginDTO;
import com.example.server.common.PageResult;
import com.example.server.vo.UserAdminVO;
import com.example.server.vo.UserProfileVO;

public interface UserService {

	UserProfileVO loginOrRegister(WxLoginDTO wxLoginDTO);

	UserProfileVO getProfile(Long userId);

	void updateProfile(Long userId, UserProfileUpdateDTO userProfileUpdateDTO);

	PageResult<UserAdminVO> pageForAdmin(UserQueryDTO userQueryDTO);
}