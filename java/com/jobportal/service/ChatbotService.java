package com.jobportal.service;

import com.jobportal.model.ChatMessage;
import com.jobportal.model.ChatSession;

import java.util.List;

/**
 * Service for managing AI-powered chatbot sessions and messages.
 */
public interface ChatbotService {

    /**
     * Creates new chat session for user.
     * 
     * @param userId User identifier
     * @return ChatSession with unique session ID
     */
    ChatSession createSession(Long userId);

    /**
     * Processes user message and returns AI-generated response.
     * 
     * @param sessionId Chat session identifier
     * @param userMessage User's message text
     * @return ChatMessage with AI response
     */
    ChatMessage processMessage(String sessionId, String userMessage);

    /**
     * Retrieves chat history for session.
     * 
     * @param sessionId Chat session identifier
     * @return List of ChatMessage in chronological order
     */
    List<ChatMessage> getChatHistory(String sessionId);

    /**
     * Closes chat session and archives conversation.
     * 
     * @param sessionId Chat session identifier
     */
    void closeSession(String sessionId);

    /**
     * Enriches AI response with job portal data based on query intent.
     * 
     * @param userId User identifier
     * @param query User query text
     * @return Contextual data from job portal database
     */
    String enrichWithPortalData(Long userId, String query);
}
