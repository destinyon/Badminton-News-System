package com.example.server.service;

import com.example.server.common.PageResult;
import com.example.server.vo.AiConversationVO;
import com.example.server.vo.AiMessageVO;

public interface AiChatService {

	Long createConversation(Long userId, String title);

	PageResult<AiConversationVO> pageConversations(Long userId, Long pageNum, Long pageSize);

	PageResult<AiMessageVO> pageMessages(Long userId, Long conversationId, Long pageNum, Long pageSize);

	AiMessageVO sendMessage(Long userId, Long conversationId, String content);
}
