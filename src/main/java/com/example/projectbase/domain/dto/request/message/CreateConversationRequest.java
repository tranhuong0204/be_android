package com.example.projectbase.domain.dto.request.message;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class CreateConversationRequest {

    private List<Long> memberIds;
}
