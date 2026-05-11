//package com.example.projectbase.service.impl;
//
//import com.example.projectbase.constant.ErrorMessage;
//import com.example.projectbase.domain.dto.request.message.CreateConversationRequest;
//import com.example.projectbase.domain.dto.request.message.SendMessageRequest;
//import com.example.projectbase.domain.dto.response.message.ConversationResponse;
//import com.example.projectbase.domain.dto.response.message.MessageResponse;
//import com.example.projectbase.domain.entity.Conversation;
//import com.example.projectbase.domain.entity.ConversationMember;
//import com.example.projectbase.domain.entity.Message;
//import com.example.projectbase.domain.entity.User;
//import com.example.projectbase.domain.mapper.ConversationMapper;
//import com.example.projectbase.domain.mapper.MessageMapper;
//import com.example.projectbase.exception.extended.NotFoundException;
//import com.example.projectbase.repository.ConversationMemberRepository;
//import com.example.projectbase.repository.ConversationRepository;
//import com.example.projectbase.repository.MessageRepository;
//import com.example.projectbase.repository.UserRepository;
//import com.example.projectbase.service.ChatService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.time.LocalDateTime;
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//@Transactional
//public class ChatServiceImpl implements ChatService {
//
//  private final ConversationRepository conversationRepository;
//
//   private final ConversationMemberRepository memberRepository;
//
//   private final MessageRepository messageRepository;
//
//   private final UserRepository userRepository;
//
//  private final MessageMapper messageMapper;
//
//   private final ConversationMapper conversationMapper;
//
//
//
//   @Override
//
//   public ConversationResponse createConversation(CreateConversationRequest req) {
//
//       Conversation convo = Conversation.builder().createdAt(LocalDateTime.now()).build();
//
//       convo = conversationRepository.save(convo);
//
//
//
//      for (Long uid : req.getMemberIds()) {
//
//          User u = userRepository.findById(uid).orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));
//
//           ConversationMember member = ConversationMember.builder()
//
//                  .id(new ConversationMember.ConversationMemberId(convo.getConvoId(), u.getId()))
//
//                   .conversation(convo)
//
//                   .user(u)
//
//                   .joinedAt(LocalDateTime.now())
//
//                   .build();
//
//           memberRepository.save(member);
//
//           convo.getMembers().add(member);
//
//       }
//
//
//
//       return conversationMapper.toResponse(convo);
//
//   }
//
//
//
//   @Override
//
//   public MessageResponse sendMessage(Long senderId, SendMessageRequest req) {
//
//       User sender = userRepository.findById(senderId).orElseThrow(() -> new NotFoundException("Sender not found"));
//
//
//
//       Conversation convo;
//
//       if (req.getConvoId() != null) {
//
//           convo = conversationRepository.findById(req.getConvoId())
//
//                   .orElseThrow(() -> new NotFoundException("Conversation not found"));
//
//      } else {
//
//          // create 1-on-1 conversation with receiver
//
//           User receiver = userRepository.findById(req.getReceiverId())
//
//                   .orElseThrow(() -> new NotFoundException("Receiver not found"));
//
//          // simple: create new conversation and members
//
//         convo = Conversation.builder().createdAt(LocalDateTime.now()).build();
//
//           convo = conversationRepository.save(convo);
//
//           ConversationMember m1 = ConversationMember.builder()
//
//                   .id(new ConversationMember.ConversationMemberId(convo.getConvoId(), sender.getId()))
//
//                  .conversation(convo).user(sender).joinedAt(LocalDateTime.now()).build();
//
//          ConversationMember m2 = ConversationMember.builder()
//
//                  .id(new ConversationMember.ConversationMemberId(convo.getConvoId(), receiver.getId()))
//
//                  .conversation(convo).user(receiver).joinedAt(LocalDateTime.now()).build();
//
//          memberRepository.save(m1);
//
//          memberRepository.save(m2);
//
//           convo.getMembers().add(m1);
//
//           convo.getMembers().add(m2);
//
//      }
//
//            Message message = Message.builder()
//
//               .conversation(convo)
//
//              .sender(sender)
//               .body(req.getBody())
//
//              .sentAt(LocalDateTime.now())
//
//              .isRead(false)
//
//               .isDeleted(false)
//              .build();
//
//
//
//       message = messageRepository.save(message);
//
//       convo.getMessages().add(message);
//
//
//
//       return messageMapper.toResponse(message);
//
//   }
//
//    @Override
//    @Transactional(readOnly = true)
//    public List<MessageResponse> getMessage(Long convoId) {
//
//        return messageRepository.findByConversationConvoIdOrderBySentAtAsc(convoId)
//
//                .stream().map(messageMapper::toResponse).collect(Collectors.toList());
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public List<ConversationResponse> getConversationForUser(Long userId) {
//        return memberRepository.findByIdUserId(userId)
//
//                .stream()
//
//                .map(cm -> conversationMapper.toResponse(cm.getConversation()))
//
//                .collect(Collectors.toList());
//    }
//}
//
//
