package com.example.server.mq.service;

import com.example.server.mq.dto.ArticleMetricMessageDTO;
import com.example.server.mq.dto.UserNotifyMessageDTO;

public interface MqProducer {

	void sendNotify(UserNotifyMessageDTO message);

	void sendArticleMetric(ArticleMetricMessageDTO message);
}
