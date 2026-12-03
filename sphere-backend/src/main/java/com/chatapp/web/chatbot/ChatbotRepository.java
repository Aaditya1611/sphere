package com.chatapp.web.chatbot;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface ChatbotRepository extends JpaRepository<ChatbotMessage, Long> {
    List<ChatbotMessage> findByUserIdAndRequestIdOrderByIdAsc(Long userId, UUID requestId);

    @Query("select m from ChatbotMessage m where m.user.id = :userId and m.id < :before order by m.id desc")
    List<ChatbotMessage> history(@Param("userId") Long userId, @Param("before") Long before, Pageable page);
}
