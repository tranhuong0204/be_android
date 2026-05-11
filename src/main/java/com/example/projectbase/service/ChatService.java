package com.example.projectbase.service;

import com.example.projectbase.domain.dto.request.message.CreateConversationRequest;
import com.example.projectbase.domain.dto.request.message.SendMessageRequest;
import com.example.projectbase.domain.dto.response.message.ConversationResponse;
import com.example.projectbase.domain.dto.response.message.MessageResponse;
import java.util.List;

public interface ChatService {

    ConversationResponse createConversation(CreateConversationRequest req);
    MessageResponse sendMessage(Long sendId, SendMessageRequest req);
    List<MessageResponse> getMessage(Long convoId);
    List<ConversationResponse> getConversationForUser(Long userId);

}
