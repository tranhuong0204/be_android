package com.example.projectbase.domain.mapper;

import com.example.projectbase.domain.dto.response.message.ConversationResponse;
import com.example.projectbase.domain.entity.Conversation;
import org.mapstruct.Mapper;

import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ConversationMapper {
    public default ConversationResponse toResponse(Conversation c) {
        return ConversationResponse.builder()
                .convoId(c.getConvoId())
                .createdAt(c.getCreatedAt())
                .memberIds(c.getMembers() == null ? java.util.List.of() : c.getMembers().stream()
                        .map(m -> m.getUser().getId()).collect(Collectors.toList()))
                .build();
    }
}
