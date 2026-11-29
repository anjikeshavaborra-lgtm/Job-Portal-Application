package com.jobportal.repository;

import com.jobportal.model.ChatMessage;
import com.jobportal.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for chat message operations.
 */
@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /**
     * Finds all messages for a session ordered by timestamp.
     */
    List<ChatMessage> findBySessionOrderByTimestampAsc(ChatSession session);

    /**
     * Finds all messages for a session ordered by timestamp descending.
     */
    List<ChatMessage> findBySessionOrderByTimestampDesc(ChatSession session);

    /**
     * Counts messages in a session.
     */
    long countBySession(ChatSession session);

    /**
     * Finds messages by query intent for analytics.
     */
    List<ChatMessage> findByQueryIntent(String queryIntent);
}
