package com.example.projectbase.domain.dto.response.message;

import lombok.*;

import java.time.LocalDateTime;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class MessageResponse {

    private Long messageId;
    private Long convoId;
    private Long senderId;
    private String body;
    private LocalDateTime sentAt;
    private boolean isRead;

}
