package com.example.projectbase.repository;

import com.example.projectbase.domain.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationConvoIdOrderBySentAtAsc(Long convoId);
}
