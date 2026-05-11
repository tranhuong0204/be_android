package com.example.projectbase.repository;

import com.example.projectbase.domain.entity.ConversationMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConversationMemberRepository extends JpaRepository<ConversationMember, ConversationMember.ConversationMemberId> {
    List<ConversationMember> findByIdUserId(Long userId);
}
