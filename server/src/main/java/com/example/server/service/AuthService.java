package com.example.server.service;

import com.example.server.dto.AdminLoginDTO;
import com.example.server.vo.AdminInfoVO;
import com.example.server.vo.LoginVO;

public interface AuthService {

	LoginVO adminLogin(AdminLoginDTO adminLoginDTO);

	AdminInfoVO getCurrentAdminInfo(String username);
}