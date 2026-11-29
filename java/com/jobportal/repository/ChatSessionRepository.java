package com.jobportal.repository;

import com.jobportal.model.AppUser;
import com.jobportal.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for chat session operations.
 */
@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, String> {

    /**
     * Finds all active sessions for a user.
     */
    List<ChatSession> findByUserAndActiveTrue(AppUser user);

    /**
     * Finds all sessions for a user.
     */
    List<ChatSession> findByUserOrderByStartedAtDesc(AppUser user);

    /**
     * Finds active sessions that haven't been updated recently (for timeout).
     */
    List<ChatSession> findByActiveTrueAndStartedAtBefore(LocalDateTime cutoffTime);

    /**
     * Finds a specific active session for a user.
     */
    Optional<ChatSession> findByIdAndUserAndActiveTrue(String id, AppUser user);

    /**
     * Finds all sessions by active status.
     */
    List<ChatSession> findByActive(boolean active);
}
