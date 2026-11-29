package com.jobportal.model;

/**
 * Chat request for AI provider communication.
 */
public class ChatRequest {
    private String message;
    private String conversationHistory;
    private String context;

    public ChatRequest() {
    }

    public ChatRequest(String message, String conversationHistory, String context) {
        this.message = message;
        this.conversationHistory = conversationHistory;
        this.context = context;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getConversationHistory() {
        return conversationHistory;
    }

    public void setConversationHistory(String conversationHistory) {
        this.conversationHistory = conversationHistory;
    }

    public String getContext() {
        return context;
    }

    public void setContext(String context) {
        this.context = context;
    }
}
