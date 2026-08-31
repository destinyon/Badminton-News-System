package com.example.server.service;

import com.example.server.mq.dto.UserNotifyMessageDTO;

public interface UserNotifyPushService {

	void push(UserNotifyMessageDTO message);
}
