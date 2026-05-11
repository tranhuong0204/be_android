package com.example.projectbase.domain.mapper;

import com.example.projectbase.domain.dto.response.message.MessageResponse;
import com.example.projectbase.domain.entity.Message;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring ")
public interface MessageMapper {
    public default MessageResponse toResponse(Message m) {
        return MessageResponse.builder()
                .messageId(m.getMessageId())
                .convoId(m.getConversation() != null ? m.getConversation().getConvoId() : null)
                .senderId(m.getSender() != null ? m.getSender().getId() : null)
                .body(m.getBody())
                .sentAt(m.getSentAt())
                .isRead(m.isRead())
                .build();
    }
}
